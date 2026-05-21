# Deploying IELTS Journey Tracker Backend on Railway

This guide provides a walkthrough for deploying your secure Express proxy backend on [Railway](https://railway.app) to connect directly with your **Supabase** database.

By hosting this backend on Railway, your Google Gemini API key is kept completely secure and hidden from the client, while all your tracking data synchronizes directly to your cloud-managed Supabase instance.

---

## 🗺️ Architectural Summary

1. **Backend Engine**: Node.js Express server running inside a Docker Container on Railway.
2. **Cloud Database**: **Supabase** (PostgreSQL-based).
3. **API Tunneling**: The mobile app communicates with your Railway URL, which proxies requests to Supabase for Auth/Data and to Google for Gemini AI analysis.

---

## 🛠️ Step 1: Prepare Your Codebase

1. Commit your project repository and push it to a **GitHub** repository.
2. Confirm that your `/backend` folder contains these files:
   - `package.json`
   - `server.js` (Express endpoints)
   - `database.js` (Supabase client configuration)
   - `Dockerfile` (Container schema)
   - `railway.json` (Railway config)

---

## 🚀 Step 2: Initialize Your Railway Project

1. Go to [Railway.app](https://railway.app/) and sign in via GitHub.
2. Click **"+ New Project"** -> **"Deploy from GitHub repo"**.
3. Select your repository.
4. In the configuration popup:
   - **Root Directory**: Set this to `/backend`.
   - Click **"Deploy Now"**.

---

## 🔑 Step 3: Configure Environment Variables

1. Click on your **Express service** in the Railway canvas.
2. Go to the **"Variables"** tab.
3. Add these mandatory keys:

| Key | Value / Instructions |
| :--- | :--- |
| `SUPABASE_URL` | Your Supabase project URL (Project Settings -> API). |
| `SUPABASE_SERVICE_ROLE_KEY` | Your Supabase **Service Role Key**. **Keep this private.** |
| `GEMINI_API_KEY` | Your Google Gemini API key. |
| `NODE_ENV` | `production` |

---

## 🌐 Step 4: Expose Your Server Domain

1. In the service panel, go to **"Settings"**.
2. Under **"Public Networking"**, click **"Generate Domain"**.
3. Copy the URL (e.g. `https://ielts-proxy.up.railway.app`).

---

## 📱 Step 5: Connect Your Android App

1. Open the **IELTS Journey** app.
2. Tap the **"Settings Gear" ⚙️** on the Dashboard.
3. Set the Synchronizer to **"Railway Server"**.
4. Paste your **Railway URL**.
5. Tap **"Test Ping Link"** -> **"Apply & Save"**.
