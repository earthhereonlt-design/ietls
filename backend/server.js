require('dotenv').config();
const express = require('express');
const cors = require('cors');
const { GoogleGenerativeAI } = require('@google/generative-ai');
const supabase = require('./database');

const app = express();
const PORT = process.env.PORT || 3000;

// Middleware Setup
app.use(cors());
app.use(express.json());

// Request logger middleware
app.use((req, res, next) => {
  console.log(`[${new Date().toISOString()}] ${req.method} ${req.url}`);
  next();
});

// Initialize Gemini API (if key is supplied)
let genAI = null;
if (process.env.GEMINI_API_KEY && process.env.GEMINI_API_KEY !== 'placeholder_key') {
  genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY);
  console.log('🤖 Gemini Generative AI Services configured successfully.');
} else {
  console.warn('⚠️ Warning: GEMINI_API_KEY is not set. AI Features will return mock simulation state.');
}

// Global Auth Middleware (Requires a valid Supabase JWT)
async function authenticateToken(req, res, next) {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1]; // Bearer <token>

  if (!token) {
    return res.status(401).json({ error: 'Access token missing. Please sign in.' });
  }

  // Use the admin client to verify the token and get the user
  const { data: { user }, error } = await supabase.auth.getUser(token);

  if (error || !user) {
    console.warn('Auth Verification Failed:', error?.message);
    return res.status(403).json({ error: 'Session expired or invalid token.' });
  }

  req.user = user;
  next();
}


// ==========================================
// 1. SYSTEM MONITORING ENDPOINTS
// ==========================================

app.get('/health', (req, res) => {
  res.json({
    status: 'healthy',
    timestamp: new Date().toISOString(),
    aiEnabled: genAI !== null,
    backendMode: 'supabase'
  });
});


// ==========================================
// 2. AUTHENTICATION SERVICES (PROXY TO SUPABASE)
// ==========================================

app.post('/auth/signup', async (req, res) => {
  const { username, password } = req.body;
  const email = `${username.toLowerCase()}@journey-ielts.internal`;

  const { data, error } = await supabase.auth.signUp({
    email,
    password,
    options: {
      data: { username: username }
    }
  });

  if (error) {
    return res.status(error.status || 400).json({ error: error.message });
  }

  res.status(201).json({
    access_token: data.session?.access_token,
    token_type: 'Bearer',
    user: data.user,
    username: username
  });
});

app.post('/auth/login', async (req, res) => {
  const { username, password } = req.body;
  const email = `${username.toLowerCase()}@journey-ielts.internal`;

  const { data, error } = await supabase.auth.signInWithPassword({
    email,
    password
  });

  if (error) {
    return res.status(error.status || 401).json({ error: error.message });
  }

  res.status(200).json({
    access_token: data.session?.access_token,
    token_type: 'Bearer',
    user: data.user,
    username: data.user.user_metadata?.username || username
  });
});


// ==========================================
// 3. SCORE ANALYTICS SERVICES (CRUD)
// ==========================================

app.get('/api/scores', authenticateToken, async (req, res) => {
  const { data, error } = await supabase
    .from('scores')
    .select('*')
    .eq('user_id', req.user.id)
    .order('date', { ascending: true });

  if (error) return res.status(400).json({ error: error.message });
  res.json(data);
});

app.post('/api/scores', authenticateToken, async (req, res) => {
  const scoreData = { ...req.body, user_id: req.user.id };
  // Remove ID if provided to let Supabase/Postgres handle it or if using UUIDs
  if (!scoreData.id) delete scoreData.id;

  const { data, error } = await supabase
    .from('scores')
    .insert([scoreData])
    .select();

  if (error) return res.status(400).json({ error: error.message });
  res.status(201).json(data);
});

app.patch('/api/scores', authenticateToken, async (req, res) => {
  const { id } = req.query;
  const cleanId = id.startsWith('eq.') ? id.substring(3) : id;

  const { data, error } = await supabase
    .from('scores')
    .update(req.body)
    .eq('id', cleanId)
    .eq('user_id', req.user.id)
    .select();

  if (error) return res.status(400).json({ error: error.message });
  res.json(data);
});

app.delete('/api/scores', authenticateToken, async (req, res) => {
  const { id } = req.query;
  const cleanId = id.startsWith('eq.') ? id.substring(3) : id;

  const { error } = await supabase
    .from('scores')
    .delete()
    .eq('id', cleanId)
    .eq('user_id', req.user.id);

  if (error) return res.status(400).json({ error: error.message });
  res.status(200).json({ success: true });
});


// ==========================================
// 4. VOCABULARY DATABASE SERVICES (CRUD)
// ==========================================

app.get('/api/vocabulary', authenticateToken, async (req, res) => {
  const { data, error } = await supabase
    .from('vocabulary')
    .select('*')
    .eq('user_id', req.user.id)
    .order('created_at', { ascending: false });

  if (error) return res.status(400).json({ error: error.message });
  res.json(data);
});

app.post('/api/vocabulary', authenticateToken, async (req, res) => {
  const vocabData = { ...req.body, user_id: req.user.id };
  if (!vocabData.id) delete vocabData.id;

  const { data, error } = await supabase
    .from('vocabulary')
    .insert([vocabData])
    .select();

  if (error) return res.status(400).json({ error: error.message });
  res.status(201).json(data);
});

app.delete('/api/vocabulary', authenticateToken, async (req, res) => {
  const { id } = req.query;
  const cleanId = id.startsWith('eq.') ? id.substring(3) : id;

  const { error } = await supabase
    .from('vocabulary')
    .delete()
    .eq('id', cleanId)
    .eq('user_id', req.user.id);

  if (error) return res.status(400).json({ error: error.message });
  res.status(200).json({ success: true });
});


// ==========================================
// 5. SECURE SERVER-SIDE GEMINI API PROXY
// ==========================================

// Helper to sanitize JSON from markdown wrapper fences
function cleanGeminiJsonResponse(rawText) {
  let cleaned = rawText.trim();
  if (cleaned.startsWith('```json')) {
    cleaned = cleaned.substring(7);
  } else if (cleaned.startsWith('```')) {
    cleaned = cleaned.substring(3);
  }
  if (cleaned.endsWith('```')) {
    cleaned = cleaned.substring(0, cleaned.length - 3);
  }
  return cleaned.trim();
}

app.post('/api/gemini/synonyms', authenticateToken, async (req, res) => {
  const { text } = req.body;
  if (!text) return res.status(400).json({ error: 'No text provided.' });

  if (!genAI) {
    return res.json({
      word: text,
      band6: { synonym: "Basic", meaning: "Placeholder", collocations: [], exampleSentence: "" },
      band7: { synonym: "Good", meaning: "Placeholder", collocations: [], exampleSentence: "" },
      band8: { synonym: "Advanced", meaning: "Placeholder", collocations: [], exampleSentence: "" },
      band9: { synonym: "Premier", meaning: "Placeholder", collocations: [], exampleSentence: "" }
    });
  }

  try {
    const model = genAI.getGenerativeModel({ model: "gemini-1.5-flash" });
    const prompt = `Act as an IELTS tutor. Word: '${text}'. Generate JSON with band6-9 synonyms, partOfSpeech, meaning, collocations, exampleSentence.`;
    const result = await model.generateContent(prompt);
    const textRes = await result.response.text();
    res.json(JSON.parse(cleanGeminiJsonResponse(textRes)));
  } catch (err) {
    res.status(502).json({ error: 'AI analysis failed.' });
  }
});

app.post('/api/gemini/sentences', authenticateToken, async (req, res) => {
  const { word } = req.body;
  if (!word) return res.status(400).json({ error: 'No word provided.' });

  if (!genAI) {
    return res.json({ band6: "...", band7: "...", band8: "...", band9: "..." });
  }

  try {
    const model = genAI.getGenerativeModel({ model: "gemini-1.5-flash" });
    const prompt = `Generate 4 IELTS sentences (Band 6-9) for word: '${word}'. Return JSON only.`;
    const result = await model.generateContent(prompt);
    const textRes = await result.response.text();
    res.json(JSON.parse(cleanGeminiJsonResponse(textRes)));
  } catch (err) {
    res.status(502).json({ error: 'AI sentence generation failed.' });
  }
});

app.post('/api/gemini/insights', authenticateToken, async (req, res) => {
  const { scoresTextList } = req.body;
  if (!scoresTextList) return res.status(400).json({ error: 'No scores provided.' });

  if (!genAI) {
    return res.json({ insights: ["Mock insight 1", "Mock insight 2", "Mock insight 3"] });
  }

  try {
    const model = genAI.getGenerativeModel({ model: "gemini-1.5-flash" });
    const prompt = `Analyze these IELTS scores: ${scoresTextList}. Return 3 concise coaching insights in a JSON array named 'insights'.`;
    const result = await model.generateContent(prompt);
    const textRes = await result.response.text();
    res.json(JSON.parse(cleanGeminiJsonResponse(textRes)));
  } catch (err) {
    res.status(502).json({ error: 'AI insight analysis failed.' });
  }
});

app.listen(PORT, () => {
  console.log(`🚀 IELTS Journey Backend running with Supabase integration on Port ${PORT}...`);
});
