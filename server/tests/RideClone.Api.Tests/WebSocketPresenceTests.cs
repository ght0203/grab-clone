using System.Net;
using System.Net.WebSockets;
using System.Text;
using System.Text.Json;
using Microsoft.AspNetCore.Mvc.Testing;

namespace RideClone.Api.Tests;

// xUnit creates a new instance per test, so every test gets a fresh server.
public sealed class WebSocketPresenceTests : IDisposable
{
    private readonly WebApplicationFactory<Program> _factory = new();
    private readonly CancellationTokenSource _timeout = new(TimeSpan.FromSeconds(5));

    public void Dispose()
    {
        _timeout.Dispose();
        _factory.Dispose();
    }

    [Theory]
    [InlineData("RIDER")]
    [InlineData("DRIVER")]
    public async Task Connect_with_valid_role_opens_socket(string role)
    {
        using var socket = await ConnectAsync($"role={role}&id=user-1");

        Assert.Equal(WebSocketState.Open, socket.State);
    }

    [Theory]
    [InlineData("id=user-1")]
    [InlineData("role=ADMIN&id=user-1")]
    [InlineData("role=RIDER")]
    public async Task Connect_with_bad_query_is_rejected_with_400(string query)
    {
        var error = await Assert.ThrowsAnyAsync<Exception>(() => ConnectAsync(query));

        Assert.Contains("400", error.Message);
    }

    [Fact]
    public async Task Plain_http_request_to_ws_is_rejected_with_400()
    {
        using var client = _factory.CreateClient();

        var response = await client.GetAsync("/ws?role=RIDER&id=rider-1", _timeout.Token);

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task Ping_is_answered_with_pong()
    {
        using var rider = await ConnectAsync("role=RIDER&id=rider-1");

        await SendPingAsync(rider, "rider-1");
        var pong = await ReadPongAsync(rider, "rider-1");

        Assert.Equal(1, pong.GetProperty("v").GetInt32());
        Assert.Equal("server", pong.GetProperty("senderId").GetString());
        Assert.Equal("RIDER", pong.GetProperty("payload").GetProperty("fromRole").GetString());
    }

    [Fact]
    public async Task Heartbeat_is_broadcast_with_online_counts()
    {
        using var rider = await ConnectAndSyncAsync("RIDER", "rider-1");
        using var driver = await ConnectAndSyncAsync("DRIVER", "driver-1");

        await SendPingAsync(driver, "driver-1");
        var seenByRider = await ReadPongAsync(rider, "driver-1");

        var online = seenByRider.GetProperty("payload").GetProperty("online");
        Assert.Equal(1, online.GetProperty("riders").GetInt32());
        Assert.Equal(1, online.GetProperty("drivers").GetInt32());
    }

    [Fact]
    public async Task Disconnected_client_is_no_longer_counted()
    {
        using var rider = await ConnectAndSyncAsync("RIDER", "rider-1");
        using var driver = await ConnectAndSyncAsync("DRIVER", "driver-1");

        await driver.CloseAsync(WebSocketCloseStatus.NormalClosure, "bye", _timeout.Token);

        // Removal is asynchronous, so ping until it shows up (the timeout fails the test).
        int drivers;
        do
        {
            await SendPingAsync(rider, "rider-1");
            var pong = await ReadPongAsync(rider, "rider-1");
            drivers = pong.GetProperty("payload").GetProperty("online").GetProperty("drivers").GetInt32();
        } while (drivers != 0);
    }

    [Fact]
    public async Task Malformed_message_does_not_drop_the_connection()
    {
        using var rider = await ConnectAsync("role=RIDER&id=rider-1");

        await SendTextAsync(rider, "this is not json");
        await SendPingAsync(rider, "rider-1");

        await ReadPongAsync(rider, "rider-1");
    }

    private Task<WebSocket> ConnectAsync(string query) =>
        _factory.Server.CreateWebSocketClient()
            .ConnectAsync(new Uri($"ws://localhost/ws?{query}"), _timeout.Token);

    private async Task<WebSocket> ConnectAndSyncAsync(string role, string id)
    {
        var socket = await ConnectAsync($"role={role}&id={id}");
        await SendPingAsync(socket, id);
        await ReadPongAsync(socket, id);
        return socket;
    }

    private Task SendPingAsync(WebSocket socket, string senderId) =>
        SendTextAsync(socket, JsonSerializer.Serialize(new
        {
            v = 1,
            type = "PING",
            tripId = (string?)null,
            senderId,
            timestamp = DateTimeOffset.UtcNow,
            payload = new { }
        }));

    private Task SendTextAsync(WebSocket socket, string text) =>
        socket.SendAsync(Encoding.UTF8.GetBytes(text), WebSocketMessageType.Text, true, _timeout.Token);

    // Skips heartbeats from other clients until the PONG for fromId arrives.
    private async Task<JsonElement> ReadPongAsync(WebSocket socket, string fromId)
    {
        var buffer = new byte[4096];
        while (true)
        {
            var result = await socket.ReceiveAsync(buffer.AsMemory(), _timeout.Token);
            Assert.Equal(WebSocketMessageType.Text, result.MessageType);
            Assert.True(result.EndOfMessage);

            using var doc = JsonDocument.Parse(buffer.AsMemory(0, result.Count));
            var root = doc.RootElement;
            if (root.GetProperty("type").GetString() == "PONG" &&
                root.GetProperty("payload").GetProperty("fromId").GetString() == fromId)
                return root.Clone();
        }
    }
}
