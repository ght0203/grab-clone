using RideClone.Api.Presence;

var builder = WebApplication.CreateBuilder(args);
// Singleton: one shared list of connected clients for the whole server.
builder.Services.AddSingleton<PresenceHub>();

var app = builder.Build();
app.UseWebSockets();

app.Map("/ws", async (HttpContext context, PresenceHub hub) =>
{
    string role = context.Request.Query["role"].ToString();
    string id = context.Request.Query["id"].ToString();

    if (!context.WebSockets.IsWebSocketRequest || role is not ("RIDER" or "DRIVER") || string.IsNullOrWhiteSpace(id))
    {
        context.Response.StatusCode = StatusCodes.Status400BadRequest;
        return;
    }

    using var socket = await context.WebSockets.AcceptWebSocketAsync();
    // The request stays open for as long as this method is running.
    await hub.RunAsync(new Client(id, role, socket), context.RequestAborted);
});

app.Run();
