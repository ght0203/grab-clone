using System.Text.Json;

namespace RideClone.Api.Tests;

public class ContractFixtureTests
{
    [Theory]
    [InlineData("ping", "PING")]
    [InlineData("pong", "PONG")]
    [InlineData("driver_location", "DRIVER_LOCATION")]
    [InlineData("ride_request", "RIDE_REQUEST")]
    [InlineData("ride_accept", "RIDE_ACCEPT")]
    [InlineData("ride_status", "RIDE_STATUS")]
    public void Fixture_has_v1_envelope(string file, string expectedType)
    {
        var path = Path.Combine(AppContext.BaseDirectory, "contracts", $"{file}.json");
        using var doc = JsonDocument.Parse(File.ReadAllText(path));
        var root = doc.RootElement;

        Assert.Equal(1, root.GetProperty("v").GetInt32());
        Assert.Equal(expectedType, root.GetProperty("type").GetString());
        foreach (var field in new[] { "tripId", "senderId", "timestamp", "payload" })
            Assert.True(root.TryGetProperty(field, out _), $"missing {field}");
    }
}
