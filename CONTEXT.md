# TESS personal finance

## Language

**Slip**: A bank transfer image used as evidence for a ledger entry. Reading a slip does not verify settlement with the bank.

**Entry**: A recorded financial event, pending review or confirmed, including amount, date, payer, account, category and recipient.

**Payer**: The person or local agent attributed to an entry.

**Account**: A user-defined grouping of entries with optional masked card details. It is not a bank connection.

**Category**: Food, Home, Fashion or Other, as in the authoritative prototype.

**Agent**: A local spending-analysis and bookkeeping rule identity. It cannot authorize payments.

**Reference**: The user-owned website in android-app/repo defining visual states and interactions.

**Satang**: Integer minor unit (1/100 THB). All stored and computed amounts are Long satang; formatting happens only at the UI edge.

**transRef**: The bank transaction reference read from a slip (text or mini-QR). Used for de-duplication, never as proof of payment.

**SlipReader**: The OCR seam. Turns a slip bitmap into text lines; the ONNX engine is one implementation.

**Visual invariant**: Refactors must render pixel-identical frames; only transitions between states may gain motion.
