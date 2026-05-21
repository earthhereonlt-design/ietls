# Deploying IELTS Journey Tracker Backend on Railway

This guide provides a comprehensive walkthrough for deploying your production-ready Express + database backend on [Railway](https://railway.app). 

By hosting this backend on Railway, your mobile client's Gemini API key is kept completely secure and hidden behind a proxy, and your scores data transitions onto a cloud-based PostgreSQL cluster automatically!

---

## 🗺️ Architectural Summary

1. **Backend Engine**: Node.js Express server running inside a Docker Container.
2. **Production Database**: PostgreSQL (automatically linked by Railway).
3. **API Tunneling**: The mobile app communicates with your Railway URL, which handles User Signup, Signin, Scores Logging, Vocabulary Saving, and secure proxied calls to the Google Gemini API.

---

## 🛠️ Step 1: Prepare Your Codebase

1. Commit your project repository and push it to a **GitHub** repository (either Public or Private).
2. Confirm that your `/backend` folder contains the following files:
   - `package.json` (Dependencies and Node launcher)
   - `server.js` (Express endpoints)
   - `database.js` (Polymorphic database router for PostgreSQL/SQLite)
   - `Dockerfile` (Container schema)
   - `railway.json` (Railway config directives)

---

## 🚀 Step 2: Initialize Your Railway Project

1. Go to [Railway.app](https://railway.app/) and sign in using your **GitHub account**.
2. Click **"+ New Project"** in the top right corner of the dashboard dashboard.
3. Select **"Deploy from GitHub repo"** from the drop-down panel.
4. Select your newly pushed repository.
5. In the configuration popup:
   - **Root Directory**: Set this to `/backend` (this ensures Railway targets the Node.js code, not the Android root).
   - Click **"Deploy Now"**.

---

## 🗄️ Step 3: Provision PostgreSQL on Railway

Railway makes setting up a cloud SQL database incredibly easy:

1. Inside your Railway project canvas, click the **"Add"** or **"New"** button.
2. Choose **"Database"** and select **"Add PostgreSQL"**.
3. Railway will spin up a PostgreSQL instance.
4. **The Magic Part**: Railway automatically injects a `DATABASE_URL` environment variable into your Node.js container service config. Your backend's `database.js` is built to autodetect this variable and dynamically create your users, scores, and vocabulary tables inside PostgreSQL immediately!

---

## 🔑 Step 4: Configure Environment Variables

1. Click on your **Express service box** in the Railway canvas.
2. Navigate to the **"Variables"** tab in the side detail panel.
3. Click **"New Variable"** and add the following keys:

| Key | Value / Instructions |
| :--- | :--- |
| `SUPABASE_URL` | Your Supabase project URL (e.g., `https://xyz.supabase.co`). |
| `SUPABASE_SERVICE_ROLE_KEY` | Your Supabase **Service Role Key** (found in Project Settings -> API). **Never share this key.** |
| `GEMINI_API_KEY` | Your Google Gemini API key from AI Studio. |
| `NODE_ENV` | `production` |

> ⚠️ **Database Note**: You **do not** need to provision a separate PostgreSQL on Railway. Your backend will connect to your existing **Supabase** instance using the credentials above. Ensure your `scores` and `vocabulary` tables are created in Supabase with RLS policies or use the Service Role key for backend access.

---

## 🌐 Step 5: Expose Your Server Custom Domain

By default, Railway builds containers privately. We need to generate a public domain link so your Android application can communicate with it:

1. Still inside your Express service detail panel, go to the **"Settings"** tab.
2. Find the **"Public Networking"** section.
3. Click **"Generate Domain"** (or configure a custom subdomain like `my-ielts-tracker.up.railway.app`).
4. Copy the generated domain URL (e.g. `https://ielts-journey-production.up.railway.app`).

---

## 📱 Step 6: Connect Your Android App

1. Launch the **IELTS Journey** app on your device or emulation stream.
2. Log in or access the main Dashboard screen.
3. Click the **"Settings Gear Icon" ⚙️** in the top-right header corner of the screen. This displays your **Cloud Connect Hub**.
4. Set the **Synchronizer** segment status to **"Railway Server"**.
5. Paste your copied public domain URL inside the **Railway URL field**.
6. Press **"Test Ping Link"**!
   - You should see a glowing green **"Online (XXX ms)"** status confirmation.
7. Click **"Apply & Save"**!
8. Return to the Login screen or Signup panel, create an account, and experience full, cloud-synchronized tracking with complete API key shielding safely!
