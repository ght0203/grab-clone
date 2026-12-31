using System.Net.WebSockets;

namespace RideClone.Api.Presence;

public sealed class Client(string id, string role, WebSocket socket)
{
    // A WebSocket allows only one send at a time.
    private readonly SemaphoreSlim _sendLock = new(1, 1);

    public string Id { get; } = id;
    public string Role { get; } = role;
    public WebSocket Socket { get; } = socket;

    public async Task SendAsync(ReadOnlyMemory<byte> message, CancellationToken token)
    {
        await _sendLock.WaitAsync(token);
        try
        {
            if (Socket.State == WebSocketState.Open)
                await Socket.SendAsync(message, WebSocketMessageType.Text, true, token);
        }
        finally
        {
            _sendLock.Release();
        }
    }

    public async Task CloseAsync(CancellationToken token)
    {
        await _sendLock.WaitAsync(token);
        try
        {
            await Socket.CloseOutputAsync(WebSocketCloseStatus.NormalClosure, "bye", token);
        }
        finally
        {
            _sendLock.Release();
        }
    }
}
