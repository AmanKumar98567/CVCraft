package com.example.cvcraft

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.android.volley.RequestQueue
import com.android.volley.Response
import com.android.volley.RetryPolicy
import com.android.volley.VolleyError
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.example.cvcraft.ui.theme.CVCraftTheme
import com.itextpdf.text.pdf.PdfReader
import com.itextpdf.text.pdf.parser.PdfTextExtractor
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    var url = "https://api.openai.com/v1/chat/completions"
    var result = mutableStateOf("Wait for result.")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CVCraftTheme {
                ResumeApp()
            }
        }
    }

    @Composable
    fun ResumeApp() {
        var selectedTab by remember { mutableStateOf(0) }

        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.List, contentDescription = "Resume") },
                        label = { Text("Resume Analysis") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF3F51B5),
                            selectedTextColor = Color(0xFF3F51B5),
                            indicatorColor = Color(0xFFE8EAF6)
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Home, contentDescription = "ChatBot") },
                        label = { Text("AI Chat Bot") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF3F51B5),
                            selectedTextColor = Color(0xFF3F51B5),
                            indicatorColor = Color(0xFFE8EAF6)
                        )
                    )
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (selectedTab) {
                    0 -> ResumeAnalysisScreen()
                    1 -> GenieChatScreen()
                }
            }
        }
    }

    @Composable
    fun ResumeResultDialog(onDismiss: () -> Unit, isLoading: Boolean) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.9f).padding(8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color(0xFF009688))
                        Spacer(Modifier.height(16.dp))
                        Text("Analyzing resume...", fontSize = 16.sp, color = Color(0xFF37474F))
                    } else {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Result", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                            Spacer(Modifier.height(12.dp))
                            Text(text = result.value, fontSize = 17.sp, color = Color(0xFF37474F))
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009688)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Close", color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun GenieChatScreen(modifier: Modifier = Modifier) {
        var query by remember { mutableStateOf("") }
        var question by remember { mutableStateOf("Question") }
        var response by remember { mutableStateOf("Response") }
        var isLoading by remember { mutableStateOf(false) }
        val context = LocalContext.current

        Column(
            modifier = modifier.fillMaxSize().background(Color(0xFFF5F5F5)).padding(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(8.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3F51B5))
                ) {
                    Text(text = question, modifier = Modifier.padding(12.dp), color = Color.White)
                }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF009688))
                ) {
                    Text(text = response, modifier = Modifier.padding(12.dp), color = Color.White)
                }
            }

            OutlinedTextField(
                value = query,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF3F51B5),
                    cursorColor = Color(0xFF3F51B5),
                    focusedTextColor = Color(0xFF37474F),    // Dark Gray (#A9A9A9)
                    unfocusedTextColor = Color(0xFF37474F),  // Dark Gray (#A9A9A9)

                ),
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                placeholder = { Text("Enter your query") },
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    IconButton(onClick = {
                        if (query.isNotBlank()) {
                            isLoading = true
                            response = "Please wait..."
                            question = query
                            sendRequest(
                                context = context,
                                query = query,
                                onResult = { response = it; isLoading = false },
                                onError = { response = "Error: $it"; isLoading = false }
                            )
                            query = ""
                        } else {
                            Toast.makeText(context, "Please enter your query..", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFF3F51B5))
                    }
                }
            )
        }
    }

    fun sendRequest(
        context: Context,
        query: String,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val queue = Volley.newRequestQueue(context)

        val messages = JSONArray().apply {
            put(JSONObject().apply {
                put("role", "user")
                put("content", query)
            })
        }

        val jsonObject = JSONObject().apply {
            put("model", "gpt-4o-mini")
            put("messages", messages)
            put("max_tokens", 200)
        }

        val request = object : JsonObjectRequest(
            Method.POST, "https://api.openai.com/v1/chat/completions", jsonObject,
            Response.Listener { response ->
                try {
                    val msg = response.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                    onResult(msg.trim())
                } catch (e: Exception) {
                    onError(e.message ?: "Parse error")
                }
            },
            Response.ErrorListener { error ->
                val errorText = error.networkResponse?.data?.let { String(it) } ?: "Unknown error"
                onError(errorText)
            }
        ) {
            override fun getHeaders(): MutableMap<String, String> {
                return hashMapOf(
                    "Content-Type" to "application/json",
                    "Authorization" to // just removed api from here to post on github public repository. put your own key in the format "Bearer /*your key*/"
             )
            }
        }

        queue.add(request)
    }
    @Composable
    fun ResumeAnalysisScreen() {
        var jobDescription by remember { mutableStateOf("") }
        var showDialog by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(false) }

        var resumeUri by remember { mutableStateOf<Uri?>(null) }
        var resumeAsString by remember { mutableStateOf("") }
        var pdfName by remember { mutableStateOf("") }
        val context = LocalContext.current

        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            resumeUri = uri
            uri?.let {
                resumeAsString = extractTextFromPdf(context, it)

                val cursor = context.contentResolver.query(it, null, null, null, null)
                cursor?.use { c ->
                    val nameIndex = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && nameIndex >= 0) {
                        pdfName = c.getString(nameIndex) ?: "Selected PDF"
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Upload your Resume (PDF)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 10.dp),
                        color = Color(0xFF512DA8)
                    )

                    Button(
                        onClick = { launcher.launch("application/pdf") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3F51B5)),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.List, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose PDF", color = Color.White)
                    }

                    if (pdfName.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Selected: $pdfName", fontSize = 14.sp, color = Color.DarkGray)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = jobDescription,
                        onValueChange = { jobDescription = it },
                        label = { Text("Paste Job Description") },
                        placeholder = { Text("Enter job role, requirements, skills...") },
                        modifier = Modifier.fillMaxWidth().height(360.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF3F51B5),
                            cursorColor = Color(0xFF3F51B5),
                            focusedTextColor = Color(0xFF37474F),    // Dark Gray (#A9A9A9)
                            unfocusedTextColor = Color(0xFF37474F),  // Dark Gray (#A9A9A9)

                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    when {
                        resumeUri == null -> {
                            Toast.makeText(context, "Please select a PDF resume", Toast.LENGTH_SHORT).show()
                        }
                        jobDescription.isBlank() -> {
                            Toast.makeText(context, "Please enter job description", Toast.LENGTH_SHORT).show()
                        }
                        else -> {
                            val prompt = """
                            You are an expert career coach and recruiter.  
I will provide you with a job description and a resume.  
Your task is to:  
1. Evaluate how well the resume matches the job description.  
2. Give a score out of 100 for the resume’s relevance to the job description.  
3. Provide detailed and constructive feedback on how the candidate can improve their resume to better match the job description.  

--- Job Description ---  
$jobDescription  

--- Resume ---  
$resumeAsString  

Now, please output the result in the following format:  

Score: <numeric score out of 100>  
Feedback: <detailed suggestions for improvement>  

                        """.trimIndent()

                            isLoading = true
                            getScoreAndFeedback(prompt) {
                                isLoading = false
                            }
                            showDialog = true
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009688)),
                modifier = Modifier.fillMaxWidth().height(55.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Analyze Resume", fontSize = 16.sp, color = Color.White)
            }
        }

        if (showDialog) {
            ResumeResultDialog(onDismiss = { showDialog = false }, isLoading = isLoading)
        }
    }
    fun getScoreAndFeedback(query: String, onComplete: () -> Unit) {
        val queue: RequestQueue = Volley.newRequestQueue(applicationContext)
        val messages = JSONArray()
        val userMessage = JSONObject()
        userMessage.put("role", "user")
        userMessage.put("content", query)
        messages.put(userMessage)

        val jsonObject = JSONObject()
        jsonObject.put("model", "gpt-4o-mini")
        jsonObject.put("messages", messages)
        jsonObject.put("max_tokens", 2000)

        val postRequest = object : JsonObjectRequest(
            Method.POST, url, jsonObject,
            Response.Listener { response ->
                try {
                    val responseMsg: String =
                        response.getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")
                    result.value = responseMsg.trim()
                } catch (e: Exception) {
                    result.value = "Error parsing response: ${e.message}"
                }
                onComplete() // ✅ stop loading
            },

            Response.ErrorListener { error ->
                val networkResponse = error.networkResponse
                val errorText = when {
                    networkResponse != null -> {
                        "HTTP ${networkResponse.statusCode}: ${String(networkResponse.data)}"
                    }
                    error.message != null -> {
                        "Message: ${error.message}"
                    }
                    else -> {
                        error.toString() // fallback
                    }
                }

                result.value = "Error: $errorText"
                Log.e("TAGAPI", "Volley error: $errorText", error)
                onComplete()
            }

        ) {
            override fun getHeaders(): MutableMap<String, String> {
                val params: MutableMap<String, String> = HashMap()
                params["Content-Type"] = "application/json"
                params["Authorization"] =
                        // just removed api from here to post on github public repository. put your own key in the format "Bearer /*your key*/"
                return params
            }
        }

        postRequest.setRetryPolicy(object : RetryPolicy {
            override fun getCurrentTimeout(): Int = 50000
            override fun getCurrentRetryCount(): Int = 50000
            override fun retry(error: VolleyError) {}
        })

        queue.add(postRequest)
    }

    fun extractTextFromPdf(context: Context, uri: Uri): String {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val pdfReader = PdfReader(inputStream)
            val n = pdfReader.numberOfPages

            val extractedText = StringBuilder()

            for (i in 1..n) { // note: iText pages start at 1
                extractedText.append(
                    PdfTextExtractor.getTextFromPage(pdfReader, i).trim()
                )
                extractedText.append("\n\n") // keep spacing between pages
            }

            pdfReader.close()
            extractedText.toString()
        } catch (e: Exception) {
            e.printStackTrace()
            "Failed to extract text: ${e.message}"
        }
    }


}
