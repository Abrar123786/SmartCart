# SmartCart Automation

Selenium WebDriver + TestNG + Java Maven automation project for testing and automating the **SmartCart** React grocery e-commerce frontend (`http://localhost:5173/`).

## Prerequisites

- **Java**: JDK 17 or higher
- **Apache Maven**: 3.8+
- **Browser**: Google Chrome
- **SmartCart Frontend**: Running locally at `http://localhost:5173/` (`npm run dev -- --port 5173` from the repository root)

## Project Structure

```text
smartcart-automation/
├── pom.xml
├── src/main/java/com/smartcart/
│   ├── driver/DriverManager.java
│   ├── models/Product.java
│   ├── pages/
│   │   ├── HomePage.java
│   │   ├── ProductsPage.java
│   │   └── CartPage.java
│   ├── services/ProductSelectionService.java
│   └── Main.java
├── src/test/java/com/smartcart/tests/
│   └── SmartCartTest.java
└── README.md
```

## Importing into Eclipse IDE

1. Open Eclipse IDE.
2. Select **File → Import → Maven → Existing Maven Projects**.
3. Browse to the `smartcart-automation` directory and click **Finish**.
4. Right-click the project → **Maven → Update Project** if dependencies need refreshing.

## Running Tests

Ensure the SmartCart frontend is running on `http://localhost:5173/`, then execute:

```bash
mvn clean test
```

Optional flags:
- `-Dheadless=true` to run Chrome in headless mode
- `-Dsmartcart.url=http://localhost:5173/` to override the target URL
