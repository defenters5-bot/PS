package com.pqencrypt.app.ui.auth

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pqencrypt.app.R
import com.pqencrypt.app.ui.theme.PQEncryptTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun OtpVerificationScreen(
    phoneNumber: String,
    onVerificationSuccess: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val otpLength = 6
    val otpDigits = remember { Array(otpLength) { "" } }
    val focusRequesters = remember { Array(otpLength) { FocusRequester() } }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    
    var isVerifying by remember { mutableStateOf(false) }
    var remainingTime by remember { mutableStateOf(30) }
    var canResend by remember { mutableStateOf(false) }
    
    // Countdown timer for OTP resend
    LaunchedEffect(remainingTime, canResend) {
        if (remainingTime > 0 && !canResend) {
            delay(1000)
            remainingTime--
        } else if (remainingTime == 0) {
            canResend = true
        }
    }
    
    // Auto-focus first OTP field
    LaunchedEffect(Unit) {
        focusRequesters[0].requestFocus()
    }
    
    // Handle OTP verification
    fun verifyOtp() {
        val otp = otpDigits.joinToString("")
        if (otp.length == otpLength) {
            isVerifying = true
            keyboardController?.hide()
            
            // Simulate network call
            scope.launch {
                delay(1500) // Simulate API call
                isVerifying = false
                
                // For demo, any 6-digit OTP is valid
                if (otp.all { it.isDigit() }) {
                    onVerificationSuccess()
                } else {
                    // Show error
                    snackbarHostState.showSnackbar("Invalid OTP. Please try again.")
                    // Clear OTP fields
                    otpDigits.indices.forEach { index ->
                        otpDigits[index] = ""
                        if (index == 0) {
                            focusRequesters[0].requestFocus()
                        }
                    }
                }
            }
        }
    }
    
    // Resend OTP
    fun resendOtp() {
        if (canResend) {
            // Reset timer and resend OTP
            remainingTime = 30
            canResend = false
            
            // Simulate OTP resend
            scope.launch {
                snackbarHostState.showSnackbar("OTP resent to $phoneNumber")
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.verify_phone)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Surface(
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Verification code sent message
                Text(
                    text = stringResource(R.string.verification_code_sent_to),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Phone number
                Text(
                    text = phoneNumber,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // OTP Input Fields
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(otpLength) { index ->
                        val hasFocus = remember { mutableStateOf(false) }
                        val borderColor = when {
                            hasFocus.value -> MaterialTheme.colorScheme.primary
                            otpDigits[index].isNotEmpty() -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        }
                        
                        val animatedBorderAlpha by animateFloatAsState(
                            targetValue = if (hasFocus.value) 1f else 0.5f,
                            label = "borderAlpha"
                        )
                        
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = 1.dp,
                                    color = borderColor.copy(alpha = animatedBorderAlpha),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .background(
                                    color = if (hasFocus.value) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    focusRequesters[index].requestFocus()
                                    keyboardController?.show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = otpDigits[index],
                                onValueChange = { value ->
                                    if (value.length <= 1) {
                                        otpDigits[index] = value
                                        
                                        // Move to next field if a digit was entered
                                        if (value.isNotEmpty() && index < otpLength - 1) {
                                            focusRequesters[index + 1].requestFocus()
                                        }
                                        
                                        // Auto-submit if last digit was entered
                                        if (index == otpLength - 1 && value.isNotEmpty()) {
                                            verifyOtp()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequesters[index])
                                    .onFocusChanged { hasFocus.value = it.isFocused },
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        verifyOtp()
                                    }
                                ),
                                singleLine = true,
                                maxLines = 1,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // Verify Button
                Button(
                    onClick = { verifyOtp() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = otpDigits.all { it.isNotEmpty() } && !isVerifying
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.verify).uppercase(),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Resend OTP
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.didnt_receive_code),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                    
                    Spacer(modifier = Modifier.width(4.dp))
                    
                    TextButton(
                        onClick = { resendOtp() },
                        enabled = canResend
                    ) {
                        Text(
                            text = if (canResend) {
                                stringResource(R.string.resend_otp)
                            } else {
                                stringResource(R.string.resend_in_seconds, remainingTime)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (canResend) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                }
                            )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Alternative verification methods
                TextButton(
                    onClick = { /* TODO: Show alternative verification methods */ },
                    modifier = Modifier.padding(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.trouble_receiving_code),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.width(4.dp))
                    
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OtpVerificationScreenPreview() {
    PQEncryptTheme {
        OtpVerificationScreen(
            phoneNumber = "+1 (555) 123-4567",
            onVerificationSuccess = {},
            onBackClick = {}
        )
    }
}
