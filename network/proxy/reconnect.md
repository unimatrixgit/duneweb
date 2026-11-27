# Return to the last successful backend

Use Simple Reconnect 1.1.0 on the Velocity proxy only. Its successful
ServerConnectedEvent records the authenticated UUID and registered backend in
local SQLite. PlayerChooseInitialServerEvent pings that server before selecting
it. Missing, removed or offline destinations retain Velocity's existing
spacing-guild fallback. It does not change backend admission, bank, House,
inventory, ender chest, smuggling or ban rules.

Source: https://github.com/sardidefcon/simple-reconnect/tree/9659b3e1f69a3bafcd092faeea9536641d193cc3

Release: https://modrinth.com/plugin/simple-reconnect/version/qcFMObz9

Artifact: SimpleReconnect-1.1.0.jar, 24,551,615 bytes.
SHA256: 96919f88f051c2e434b6e7e02c905eca45a17b7bdc5c8cee78e038bed903dd99

The exact artifact's bundled SQLite driver passed an isolated create, insert,
second-backend update and read probe. Gateway scan fil_01M83RC1K700A4PNXXBHVZQC88
reported no_detection. Install the complete artifact; do not split or strip it.
Copy reconnect-config.yml to plugins/reconnect/config.yml before restarting
dune-proxy.service. Keep storage local; this feature needs no website tunnel.
Do not seed guessed player destinations. First-time players use the lobby;
subsequent successful backend connections establish their own saved target.
Backends still perform their normal current profile and arrival checks.

Rollback: stop the proxy, remove only SimpleReconnect-1.1.0.jar, then start the
same unit. Preserve plugins/reconnect/reconnect.db for a later restoration.
