using System.Collections.Concurrent;
using System.Net.WebSockets;
using System.Text.Json;

namespace RideClone.Api.Presence;

public sealed class PresenceHub
{
    private const int MaxMessageBytes = 64 * 1024;

    // Used as a thread-safe set: many connections add and remove at once.
    private readonly ConcurrentDictionary<Client, byte> _clients = new();

    public async Task RunAsync(Client client, CancellationToken token)
    {
        _clients.TryAdd(client, 0);
        try
        {
            var buffer = new byte[4096];
            using var message = new MemoryStream();
            while (true)
            {
                var result = await client.Socket.ReceiveAsync(buffer.AsMemory(), token);
                if (result.MessageType == WebSocketMessageType.Close)
                {
                    // Remove before replying, so the counts are right once the close completes.
                    _clients.TryRemove(client, out _);
                    await client.CloseAsync(token);
                    return;
                }

                // One message can arrive in several pieces.
                message.Write(buffer, 0, result.Count);
                if (message.Length > MaxMessageBytes) return;
                if (!result.EndOfMessage) continue;

                if (IsPing(message.ToArray()))
                    await BroadcastAsync(CreatePong(client), token);
                message.SetLength(0);
            }
        }
        catch (Exception e) when (e is WebSocketException or OperationCanceledException)
        {
            // The phone lost signal or the app was killed: normal on mobile.
        }
        finally
        {
            _clients.TryRemove(client, out _);
        }
    }

    private static bool IsPing(byte[] json)
    {
        try
        {
            using var doc = JsonDocument.Parse(json);
            var root = doc.RootElement;
            return root.ValueKind == JsonValueKind.Object
                && root.TryGetProperty("v", out var v) && v.ValueKind == JsonValueKind.Number
                && v.TryGetInt32(out var version) && version == 1
                && root.TryGetProperty("type", out var type) && type.ValueKind == JsonValueKind.String
                && type.GetString() == "PING";
        }
        catch (JsonException)
        {
            return false;
        }
    }

    private byte[] CreatePong(Client from) =>
        JsonSerializer.SerializeToUtf8Bytes(new
        {
            v = 1,
            type = "PONG",
            tripId = (string?)null,
            senderId = "server",
            timestamp = DateTimeOffset.UtcNow,
            payload = new
            {
                fromId = from.Id,
                fromRole = from.Role,
                online = new
                {
                    riders = _clients.Keys.Count(c => c.Role == "RIDER"),
                    drivers = _clients.Keys.Count(c => c.Role == "DRIVER")
                }
            }
        });

    private async Task BroadcastAsync(byte[] message, CancellationToken token)
    {
        foreach (var client in _clients.Keys)
        {
            try
            {
                await client.SendAsync(message, token);
            }
            catch (Exception e) when (e is WebSocketException or ObjectDisposedException)
            {
                // One dead client must not stop the others from getting the message.
                _clients.TryRemove(client, out _);
            }
        }
    }
}
