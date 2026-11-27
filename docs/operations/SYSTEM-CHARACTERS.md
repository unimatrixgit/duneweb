# System character identities

System characters use the existing J.A.R.V.I.S. record-key service (`SYS-ID`). Their random Minecraft UUIDs are synthetic identifiers, not claims to real Minecraft accounts. They have no password login, session access, player permissions, staff rank or directory entry.

The approved catalogue defines names, fictional affiliations and narrowly scoped quest capabilities. These capabilities are service metadata; a quest adapter must still validate the relevant House, quest, reward policy and recipient. A character identity alone cannot grant XP or execute arbitrary commands.

After deployment, a server administrator may run `scripts/provision-system-characters.mjs --actor=<current-owner-account-id>` with the normal application environment for a read-only inventory; append `--apply` to provision approved characters. The owner principal is checked again inside every issuance transaction. Repeating the command preserves account IDs, synthetic UUIDs and keys. A conflicting real username or altered/revoked identity stops provisioning for review instead of overwriting data.

No elected appointment, clan/company membership, mailbox or bank account is created by this adapter. Gurney's fictional remit is warfare and kits, not a political Mentat office.
