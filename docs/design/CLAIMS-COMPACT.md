# Compact claims page

Reusable clan/company design: `1.0.0.9.organisation.claims`.
Implementation: `cp-v2-claims.mjs` and `cp-v2-claims.css`.

Default view: four summary cards, Home Block, claimed-area table. Unknown live
values stay unknown; simulated data never fills the live summary or land table.
One collapsed section contains the existing temporary upgrade simulator. A
second contains charter artwork and essential rules, with the complete prices
linked to Rates & Charges. Keep both sections closed initially.

Use the existing dark teal/green dev palette and outlined gold accents. Avoid
large solid orange/gold buttons. Company uses the same structure and its own
artwork; its unconnected simulation remains explicitly unavailable.

Validation: browser fixture at 1200, 760 and 390 pixels; collapsed initial state,
expansion, artwork loading, no horizontal overflow or script errors. Existing
claim-command and tariff tests remain green. No payment, ownership or game
bridge behavior changed.
