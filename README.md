# M-Pesa Ledger Book

An Android application for tracking and managing M-Pesa transactions by automatically parsing SMS messages from Safaricom.

## Features

- **Automatic SMS Parsing**: Reads and parses M-Pesa SMS messages automatically
- **Transaction Tracking**: Tracks all transaction types (Received, Sent, Paybill, Buy Goods, Withdrawals, etc.)
- **Summary Statistics**: View totals for received, sent, fees, and net change
- **Search Functionality**: Search transactions by description, phone number, or reference
- **Date Grouping**: Transactions grouped by calendar day
- **Material Design 3**: Modern, beautiful UI with dark theme support
- **CSV Export**: Export transactions to CSV format (optional)

## Architecture

The app follows MVVM architecture with the following layers:

- **UI Layer**: Jetpack Compose screens with Material Design 3
- **ViewModel Layer**: State management and business logic
- **Repository Layer**: Data access abstraction with Flow-based reactive streams
- **Data Layer**: Room database for local storage
- **Parser Layer**: Regex-based M-Pesa message parsing

## Setup Instructions

### Prerequisites

- Android Studio Hedgehog or later
- JDK 8 or higher
- Android SDK 24+ (minimum), 34 (target)

### Build Steps

1. Clone the repository
2. Open the project in Android Studio
3. Sync Gradle files
4. Build and run on an emulator or device

### Permissions

The app requires the following permissions:
- `READ_SMS`: To read M-Pesa SMS messages
- `RECEIVE_SMS`: To receive new SMS messages (optional)

These permissions are requested at runtime on Android 6.0+.

## Testing with Sample Messages

### Method 1: Using Android Emulator

1. Open the SMS app on the emulator
2. Send yourself SMS messages using the sample messages from `app/src/main/res/raw/sample_messages.txt`
3. Grant SMS permission when prompted
4. Tap the sync button in the app
5. Transactions should appear in the list

### Method 2: Using ADB

You can inject SMS messages into the emulator using ADB:

```bash
adb shell am start -a android.intent.action.SENDTO -d sms:+254712345678 --es sms_body "MPESA You have received Ksh500.00 from JOHN DOE 254712345678 on 15/12/23 at 10:30 AM New M-PESA balance is Ksh1,500.00"
```

### Sample Messages

The app includes 15 sample M-Pesa messages covering all transaction types:
- Money received (with and without sender name)
- Money sent (with and without recipient name)
- Paybill payments
- Buy Goods payments
- ATM/Agent withdrawals
- Transaction reversals
- Fee deductions
- Balance inquiries

See `app/src/main/res/raw/sample_messages.txt` for all sample messages.

## Project Structure

```
app/src/main/java/com/cngamau/mpesaledgerbook/
├── data/
│   ├── database/          # Room entities and DAOs
│   ├── parser/            # M-Pesa message parser
│   ├── repository/        # Data repositories
│   ├── sms/              # SMS reading utilities
│   ├── model/            # Data models
│   └── export/           # CSV export functionality
├── ui/
│   ├── theme/            # Material 3 theme
│   ├── screen/
│   │   ├── home/         # Home screen
│   │   └── summary/      # Summary screen
│   ├── component/        # Reusable UI components
│   └── navigation/       # Navigation setup
└── MainActivity.kt       # Main activity
```

## Key Components

### MpesaMessageParser

Comprehensive regex-based parser that handles all M-Pesa message formats:
- Received money
- Sent money
- Paybill payments
- Buy Goods payments
- Withdrawals (ATM/Agent)
- Reversals
- Fees
- Balance inquiries

### TransactionRepository

Provides reactive data streams using Kotlin Flow:
- `getAllTransactions()`: Flow of all transactions
- `getTransactionsByDateRange()`: Filtered by date range
- `searchTransactions()`: Search functionality
- `getSummary()`: Calculated summary statistics

### Database Schema

- **Transaction Entity**: Stores all transaction details
- **Indexes**: On timestamp, transactionType, and phoneNumber for performance
- **Room Database**: Version 1 with automatic migrations

## Known Limitations

1. **SMS Format Variations**: M-Pesa SMS formats may vary. The parser handles common formats but may miss edge cases.

2. **Permission Requirements**: Android 10+ has restrictions on SMS access. Users must grant permission manually.

3. **Date Parsing**: Date parsing assumes standard M-Pesa format. Unusual formats may not parse correctly.

4. **Duplicate Detection**: Duplicate detection is based on timestamp, amount, and type. Very similar transactions may be treated as duplicates.

5. **Large SMS Volumes**: Processing large numbers of SMS messages may take time. Consider implementing pagination for very large datasets.

## Error Handling

The app includes comprehensive error handling:
- Graceful handling of malformed SMS messages
- User-friendly error messages
- Retry mechanisms for failed operations
- Loading states during async operations

## Currency Formatting

All currency amounts are formatted as "Ksh 1,234.56" using locale-aware formatting.

## Net Change Calculation

Net change is calculated as:
```
Net Change = Total Received - (Total Sent + Total Fees)
```

## Testing

### Unit Tests

Run unit tests for the parser:
```bash
./gradlew test
```

Test files are located in `app/src/test/java/com/cngamau/mpesaledgerbook/data/parser/`

### Manual Testing

1. Test with sample messages from `sample_messages.txt`
2. Verify all transaction types are parsed correctly
3. Test search functionality
4. Verify summary calculations
5. Test CSV export (if implemented)

## Dependencies

- **Hilt**: Dependency injection
- **Room**: Local database
- **Jetpack Compose**: Modern UI toolkit
- **Material Design 3**: UI components
- **Coroutines & Flow**: Asynchronous programming
- **Vico**: Chart library for Compose
- **Navigation Compose**: Navigation between screens

## License

This project is provided as-is for educational purposes.

## Contributing

Contributions are welcome! Please ensure:
- Code follows Kotlin style guidelines
- All tests pass
- New features include appropriate tests
- Documentation is updated

## Support

For issues or questions, please open an issue on the project repository.
