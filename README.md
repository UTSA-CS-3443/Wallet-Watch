# WalletWatch

## Description
WalletWatch is a JavaFX desktop application that helps users manage their personal finances. Users can track expenses, manage budgets, set savings goals, and view their spending.

## Contributors
- George
- Huy
- Esteban

## Requirements
- Java JDK 17 or newer
- IntelliJ IDEA
- Maven
- Internet connection for downloading dependencies during initial setup

## How to Run
1. Clone or download this repository.
2. Open the project in IntelliJ IDEA.
3. Allow Maven to load the required dependencies.
4. Open the Maven panel on the right.
5. Expand Plugins, then javafx.
6. Double-click javafx:run to launch the application.

Alternatively, run `mvn javafx:run` in the terminal.

## Data Storage
The application uses local CSV files in the data folder to save expenses and budget information.

## Known Issues
- The application stores data locally and does not support cloud synchronization.
- An internet connection may be required during the initial Maven setup.
