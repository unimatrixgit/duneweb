# Clan directory register

Shared renderer: website/control-panel/public/clan-directory-view.mjs.

- Visible to signed-in Clan CP users, regardless of clan membership. Keep existing session/game-access checks; no anonymous endpoint.
- Royal charter only: showcase cards at top.
- All matching active clans: table beneath, with tiny emblem, name/tag, public owner name/profile, member count, charter/institution status, homeworld and Dune establishment date.
- Last column: View clan → links directly to the standalone public clan page, never to the private dashboard.
- Existing search, homeworld/type filters and sorting apply to both sections. Search includes public owner names.
- Reuse this renderer/model for future Company CP work rather than duplicating the layout.
