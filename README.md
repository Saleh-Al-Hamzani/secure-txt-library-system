# Secure TXT Library System

**A custom encrypted file-based storage system built with Java.**

Secure TXT Library System is a desktop library management application built around a custom file-based storage architecture. Instead of relying on a traditional database engine, it uses five dedicated TXT files as its underlying data storage layer, protected by AES-256-GCM authenticated encryption.

The project demonstrates how a structured storage engine can be designed, secured, and integrated into a standalone desktop application without depending on an external database system.

![Secure TXT Library System](Secure%20TXT%20Library%20System-1.0.0.jpg)

---

## Project Highlights

- **Custom Storage Architecture:** Designed around five dedicated TXT data files rather than a traditional database.
- **AES-256-GCM Encryption:** Encrypts stored data and provides authenticated integrity protection.
- **Separate Key Storage:** Keeps the encryption key separate from application data.
- **Data Persistence:** Implements application-level data reading, writing, and storage management.
- **Legacy Data Migration:** Supports migrating existing data files into the application's dedicated data directory.
- **Standalone Windows Installer:** Packages the application for Windows distribution.

## Storage Architecture

At the core of the application is a custom file-based storage layer.

Rather than using MySQL, PostgreSQL, SQLite, or another database engine, the application manages its own storage through five encrypted text files:

| Storage File | Format |
|---|---|
| `EN.txt` | Encrypted TXT |
| `ETYP.txt` | Encrypted TXT |
| `EPG.txt` | Encrypted TXT |
| `NPR.txt` | Encrypted TXT |
| `NF.txt` | Encrypted TXT |

The application handles the storage operations and encryption internally.

**No external database engine is required.**

## Security Architecture

Data protection is implemented using the Java Cryptography Architecture (JCA).

### Encryption

- Algorithm: AES-256-GCM
- Key size: 256-bit
- Mode: Galois/Counter Mode (GCM)
- Transformation: `AES/GCM/NoPadding`

GCM provides authenticated encryption, protecting data confidentiality while allowing unauthorized modifications to be detected during authentication.

### Key Management

The encryption key is stored separately from the encrypted data files.

Default key location:

```text
%USERPROFILE%\.library_storage\library_storage.key
```

### Data Location

Application data is stored in:

```text
%LOCALAPPDATA%\SecureTxtLibrarySystem
```

This separates persistent application data from the installation directory, allowing the application to maintain its data independently of where the program is installed.

> **Important:** Back up both your encrypted data files and the encryption key. Losing the key may make the encrypted data unrecoverable.

## Data Migration

The application includes legacy data migration support to handle existing storage files when moving to the dedicated application data directory.

The migration process is designed to:

- Detect existing legacy data files.
- Move data into the centralized application storage location by copying the original files.
- Preserve the original files during migration.
- Avoid automatically selecting a source when multiple legacy locations are detected.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Core application development |
| Java Swing | Desktop user interface |
| Java Cryptography Architecture | Encryption implementation |
| AES-256-GCM | Data encryption and authentication |
| PowerShell | Build automation |
| JPackage | Windows application packaging |
| WiX Toolset | Windows installer generation |

## Installation

1. Visit the [Releases](../../releases) page.
2. Download the latest Windows installer.
3. Run the installer.
4. Follow the installation instructions.
5. Launch Secure TXT Library System.

## Build from Source

### Requirements

- JDK
- PowerShell
- .NET SDK
- WiX Toolset 5.x

### Clone the Repository

```powershell
git clone https://github.com/Saleh-Al-Hamzani/secure-txt-library-system.git

cd secure-txt-library-system
```

### Build the Installer

Run the provided build script:

```powershell
.\build-installer.ps1
```

The script handles compilation, JAR generation, and Windows installer packaging.

Generated installer location:

```text
build\installer\
```

## Project Goals

This project explores an alternative approach to application data persistence by combining:

- A custom file-based storage architecture.
- Authenticated encryption.
- Independent encryption key storage.
- Application-managed data persistence.
- Windows desktop distribution.

It demonstrates practical experience in storage system design, application security, and desktop software engineering.

## License

This project is licensed under the [MIT License](LICENSE).

---

**Developed by [Saleh Al-Hamzani](https://github.com/Saleh-Al-Hamzani)**

[GitHub Repository](https://github.com/Saleh-Al-Hamzani/secure-txt-library-system) · [Download Latest Release](../../releases)
