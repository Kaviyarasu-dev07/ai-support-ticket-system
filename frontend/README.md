# Support Ticket System — React Frontend

Simple React + Vite frontend for the AI-Powered Support Ticket System backend (`http://localhost:8080`).

## Prerequisites
- Node.js 18+ installed
- Spring Boot backend running on `http://localhost:8080`

## Run Locally
```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser.

> **Windows PowerShell tip:** If `npm` is blocked by execution policy, use `npm.cmd install` and `npm.cmd run dev` instead.

## Production Build
```bash
npm run build
npm run preview
```

## Features
- Register & Login (JWT stored in `localStorage`, auto-redirect to `/login` on `401`)
- Ticket list with keyword search, status/priority/category filters, pagination, loading & empty states
- Create ticket form (`category` and `priority` optional — backend Gemini AI suggests them)
- Ticket detail page with comments thread; `AGENT` and `ADMIN` can update status and assign
- Admin dashboard (ticket counts by status and priority, visible to `ADMIN` only)
