const { createClient } = require('@supabase/supabase-js');

// Configuration from environment variables
const supabaseUrl = process.env.SUPABASE_URL;
const supabaseServiceKey = process.env.SUPABASE_SERVICE_ROLE_KEY;

if (!supabaseUrl || !supabaseServiceKey) {
  console.error('❌ Error: SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are required for the Railway backend.');
  console.error('Please ensure they are set in your Railway Environment Variables.');
}

// Initialize the Supabase Client with Service Role Key for server-side database access
const supabase = createClient(supabaseUrl, supabaseServiceKey, {
  auth: {
    autoRefreshToken: false,
    persistSession: false
  }
});

console.log('🔌 Supabase Admin Client initialized for Railway backend.');

module.exports = supabase;
