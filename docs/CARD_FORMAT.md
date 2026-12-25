# What Tapestry reads from an NCMC card

NPCI doesn't publish this format. These notes come from community work: [NCMC_Reader_App](https://github.com/w0qs1/NCMC_Reader_App) (MIT) and [Reversing NCMC](https://nkmason.dev/posts/reversing-ncmc-spec/). Treat them as best knowledge, not a specification.

## Commands

| Step | Command | Gives |
|---|---|---|
| 1 | `SELECT 2PAY.SYS.DDF01` | Directory. Ignored if refused |
| 2 | `SELECT A0000005241010` | RuPay profile: product name, PDOL (`9F38`), log location (`9F4D`) |
| 3 | `GET PROCESSING OPTIONS` | Travel wallet block (`DF33`) and file list (`94`) |
| 4 | `READ RECORD` over the file list | Card number (`5A`), expiry (`5F24`), effective date (`5F25`) |
| 5 | `READ RECORD` on the log, usually file 16 | Gate taps |

The app has no code for `GENERATE AC`, `UPDATE RECORD`, `PUT DATA` or issuer scripts, so it can't spend from a card or change it. A test checks which commands are sent.

## Balance

`DF33`, bytes 23 to 28, as BCD paise.

## Gate taps

Each log record contains `FF 01` followed by a 96-byte Common Service Area.

| Bytes | Field |
|---|---|
| 0 | Version |
| 4, 5-6, 7-9 | Acquirer, operator and terminal of the latest tap |
| 10-12 | Minutes since the card's effective date |
| 20 (high nibble) | Status |
| 21-88 | Four history entries of 17 bytes |

A history entry:

| Bytes | Field |
|---|---|
| 0, 1-2, 3-5 | Acquirer, operator, terminal |
| 6-8 | Minutes since the effective date |
| 9-10 | Sequence |
| 11-12 | Fare, in units of 10 paise |
| 13-15 | Balance before the fare (20 bits, units of 10 paise), then status (4 bits) |

Quirks handled in code: some gates swap the entry and exit codes, so a fare always means an exit. Some bus operators write UTC.

## What the card doesn't say

- **Top-ups.** Tapestry infers one when the balance rises between two taps.
- **Station names.** The card holds gate numbers. Names come from a bundled list or from you. Lucknow's gates aren't mapped yet, so you name each one once.
- **Older trips.** The log rolls over. If money left the balance between scans with no taps to explain it, the app shows it as "Older trips".
