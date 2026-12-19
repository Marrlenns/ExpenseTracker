# Expense Tracker

A personal expense tracking web app built with Java and Spring Boot.

## Features
- Receipt recognition from photos and PDFs (QR code and Tesseract OCR)
- Automatic categorization that learns from your corrections
- Recognized receipts are added to expenses instantly, with one-click undo
- Telegram bot: send a photo or file of a receipt and it is saved
- Recurring payments (rent, subscriptions, utilities)
- Budget limits with email and Telegram notifications
- Charts and spending reports
- Russian and English interface, KGS (som) as the default currency
- Dark theme

## Tech stack
Java 17, Spring Boot, Spring Security, Thymeleaf, Flyway, Tess4J / Tesseract, Telegram Bot API

## Run
Open the project in IntelliJ IDEA and run `ExpenseTrackerApplication`, then go to http://localhost:8080
(demo: demo@example.com / demo123).
