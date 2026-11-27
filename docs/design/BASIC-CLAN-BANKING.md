# Basic clan banking and claim funding

Shared policy: node/clan-banking-policy.mjs and node/claim-funding.mjs.

- Ordinary Basic clans cannot activate clan banking. Claim upgrades use the owner's personal current account (102 or Start 108).
- Original/Keyed and Royal clans use their clan current account (105). Protected institutions retain their separate institutional banking eligibility.
- Existing Basic-clan bank identities, balances and history remain stored/readable; payment and activation rights are blocked, including legacy payment mandates. Registry reconciliation pauses their bank identity until a key restores eligibility, without replacing numbers or moving balances.
- Preserve claim entitlement identity separately from the payer. New batch rows record payer_entity_id; old rows with NULL retain their original clan-payer behavior.
- Reserve immediately; unlock immediately; settle one grouped Tax payment per source account/four-hour window. Already accepted claim liabilities retain their reservation if settlement fails.
- Mother-account financing and ownership transfer mechanics remain a later mandate layer; not enabled by this Basic-clan change.
- No game/world writes or automatic monthly-upkeep engine are introduced.
