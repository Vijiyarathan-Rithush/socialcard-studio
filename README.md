<div align="center">

# SocialCard Studio

SocialCard Studio 2.0.1 is a JavaFX desktop app for composing, reading and writing NFC tags with [SocialCard](https://github.com/Vijiyarathan-Rithush/socialcard).

![Java 25](https://img.shields.io/badge/Java-25-111111?style=for-the-badge)
[![Windows x64](https://img.shields.io/badge/Windows-x64-ff743d?style=for-the-badge)](https://github.com/Vijiyarathan-Rithush/socialcard-studio/releases)
[![SocialCard 2.0.0](https://img.shields.io/badge/SocialCard-2.0.0-111111?style=for-the-badge)](https://central.sonatype.com/artifact/io.github.vijiyarathan-rithush/socialcard/2.0.0)
[![Verify workflow](https://img.shields.io/github/actions/workflow/status/Vijiyarathan-Rithush/socialcard-studio/verify.yml?branch=main&style=for-the-badge&label=Verify)](https://github.com/Vijiyarathan-Rithush/socialcard-studio/actions/workflows/verify.yml)

</div>

## App preview (v1.0)

https://github.com/user-attachments/assets/d6f39e24-288f-430d-b630-1b96b6e4aa5f

## What it does

- Combine links, text, contacts and Wi-Fi credentials in one NDEF message.
- See the encoded NDEF size and the space remaining for two reference layouts as you edit.
- Read NTAG215 and preformatted MIFARE Classic 1K tags into the editor. Studio selects the card layout on connection.
- Confirm before overwriting a tag and verify the write by reading it back.

## Installation

### Windows x64

Download `socialcard-studio-windows-x64.zip` from [GitHub Releases](https://github.com/Vijiyarathan-Rithush/socialcard-studio/releases), extract it and open `SocialCard Studio.exe` in the extracted `SocialCard Studio` folder. Keep the folder together so the launcher can find the bundled Java runtime.

### Run from source

Install JDK 25 and Maven. If Maven uses a different JDK, set `JAVA_HOME` to your JDK 25 directory and check it with `mvn -version`.

```sh
mvn javafx:run
```

## Quick start

1. Add a record and check the size under **Tag storage**. The two estimates show which layouts can accommodate the message.
2. Connect an ACR122U PC/SC reader with its driver installed, then click **Scan for readers**.
3. Place a writable NTAG215 or NDEF-formatted Classic 1K on the reader. Click **Write to tag**, check the displayed UID (tag identifier) and confirm. Studio checks the UID again on the connection used to write.
4. Click **Read tag** to load its supported records back into the editor.

Drafts are kept in memory. Anyone who scans a tag can read any Wi-Fi credentials stored on it.

## Cards and capacity

The editor counts the bytes of the complete **NDEF** (NFC Data Exchange Format) message, including record headers. The tag also stores a **TLV** (type, length, value) wrapper. The estimates already reserve space for that wrapper.

| Card | Reference space for the NDEF message | What determines the space on the card |
| --- | ---: | --- |
| NTAG215 | 491 bytes | A typical tag advertises 496 bytes. A long message needs four TLV header bytes and one terminator byte. The reader confirms the NTAG215 product version. |
| MIFARE Classic 1K | 716 bytes | With all 15 data sectors allocated to NFC, the tag has 720 bytes for TLVs. A message that fills the allocation exactly can omit the terminator. |

Classic support requires a valid **MAD1** (MIFARE Application Directory) with a contiguous NFC allocation and an existing NDEF TLV. Fewer NFC sectors or a later NDEF starting position reduce the space available. Studio can read supported read-only layouts. Before writing it checks the allocation, access conditions and available space. Blank Classic cards need to be NDEF-formatted separately.

If a write fails, check the status at the bottom of the window. It includes the failed operation and any diagnostic returned by the reader. For example, a Classic sector authentication failure while reading the directory can indicate a blank card or a card prepared with different keys. After an interrupted write, reconnect and read the tag to inspect its contents before trying again.

## Build and verify

Run the tests with `mvn verify`. On x64 Windows, build the portable app with:

```powershell
mvn -Pwindows-exe clean package
```

The launcher is at `target/SocialCard Studio/SocialCard Studio.exe`. The portable build does not require WiX. The [Verify workflow](https://github.com/Vijiyarathan-Rithush/socialcard-studio/actions/workflows/verify.yml) checks Linux and Windows builds and uploads the portable Windows ZIP.

## Built with SocialCard

Studio uses the SocialCard Java library for NDEF encoding and NFC reader communication. See the [SocialCard Java library docs](https://docs.rithush.dev/socialcard/) for installation, Java examples and the API reference.

## Layout and colors

The layout lives in [`studio.fxml`](src/main/resources/com/rvi/studio/studio.fxml) and can be edited in Scene Builder. The charcoal surfaces and orange accents are defined in [`theme.css`](src/main/resources/com/rvi/studio/theme.css).
