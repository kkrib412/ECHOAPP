package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.theme.AgedParchment
import com.example.ui.theme.NearBlackWarm
import com.example.ui.theme.WalnutBrown
import com.example.ui.theme.WarmOffWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(viewModel: MainViewModel) {
    val currentUserRole by viewModel.currentUserRole.collectAsState()
    val currentVault by viewModel.currentVault.collectAsState()

    var userName by remember { mutableStateOf("") }
    var vaultName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var expandedJoin by remember { mutableStateOf(false) }
    var expandedCreate by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmOffWhite)
            .padding(WindowInsets.statusBars.asPaddingValues())
            .verticalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            
            // Header Logo & App Title
            Icon(
                imageVector = Icons.Default.Book,
                contentDescription = null,
                tint = WalnutBrown,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Family Archive",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = NearBlackWarm,
                style = MaterialTheme.typography.displayLarge
            )
            Text(
                text = "Preserve the light, wisdom, and life stories of those we love.",
                fontFamily = FontFamily.SansSerif,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                color = NearBlackWarm.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // STEP 1: SELECT ROLE & REGISTER
            if (currentUserRole == null) {
                Text(
                    text = "Begin Your Journey",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = NearBlackWarm,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("Enter Your Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WalnutBrown,
                        focusedLabelColor = WalnutBrown,
                        cursorColor = WalnutBrown
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("name_input"),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Who will you be in the Archive?",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = WalnutBrown,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                // ROLE 1: STORYTELLER CARD (Giant touch target, 56dp minimum bounds)
                Card(
                    onClick = {
                        if (userName.isNotBlank()) {
                            viewModel.selectRoleAndName("STORYTELLER", userName)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("select_storyteller_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = AgedParchment
                    ),
                    border = BorderStroke(1.5.dp, WalnutBrown.copy(0.4f)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .minimumInteractiveComponentSize(), // Ensure touch target is safe for elderly
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(WalnutBrown.copy(0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = WalnutBrown,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "I am the Storyteller",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = NearBlackWarm
                            )
                            Text(
                                text = "I am here to voice my memories and share my history, lessons, and blessings.",
                                fontSize = 14.sp,
                                color = NearBlackWarm.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                // ROLE 2: KEEPER CARD
                Card(
                    onClick = {
                        if (userName.isNotBlank()) {
                            viewModel.selectRoleAndName("KEEPER", userName)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("select_keeper_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = AgedParchment
                    ),
                    border = BorderStroke(1.5.dp, WalnutBrown.copy(0.4f)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .minimumInteractiveComponentSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(WalnutBrown.copy(0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = WalnutBrown,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "I am the Keeper",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = NearBlackWarm
                            )
                            Text(
                                text = "I am here to ask questions, organize files, and safeguard my family's legacy.",
                                fontSize = 14.sp,
                                color = NearBlackWarm.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                if (userName.isBlank()) {
                    Text(
                        text = "Please enter your name above first.",
                        fontSize = 13.sp,
                        color = Color.Red.copy(0.8f),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

            } else {
                // STEP 2: ASSIGNED ROLE, NOW CHOOSE OR CREATE VAULT
                val roleTitle = if (currentUserRole == "STORYTELLER") "Storyteller" else "Keeper"
                
                Text(
                    text = "Welcome, $userName ($roleTitle)",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = NearBlackWarm,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                // OPTION A: JOIN EXISTING VAULT WITH INVITE CODE
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = AgedParchment),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Have an invite code?",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = NearBlackWarm
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Enter a code shared by your family to enter their vault and start sharing.",
                            fontSize = 13.sp,
                            color = NearBlackWarm.copy(alpha = 0.75f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (!expandedJoin) {
                            Button(
                                onClick = { expandedJoin = true; expandedCreate = false },
                                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("expand_join_button")
                            ) {
                                Text("Join a Vault", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedTextField(
                                value = inviteCode,
                                onValueChange = { inviteCode = it },
                                label = { Text("Invite Code (e.g., VAULT-1234)") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = WalnutBrown,
                                    focusedLabelColor = WalnutBrown,
                                    cursorColor = WalnutBrown
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("join_invite_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = { expandedJoin = false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel", color = WalnutBrown)
                                }
                                Button(
                                    onClick = {
                                        if (inviteCode.isNotBlank()) {
                                            viewModel.joinVault(inviteCode)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.5f).testTag("join_submit_button")
                                ) {
                                    Text("Join", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // OPTION B: CREATE NEW HEIRLOOM VAULT
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = AgedParchment),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Create a New Vault",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = NearBlackWarm
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Establish a private family vault to serve as a secure heirloom container for your memories.",
                            fontSize = 13.sp,
                            color = NearBlackWarm.copy(alpha = 0.75f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (!expandedCreate) {
                            Button(
                                onClick = { expandedCreate = true; expandedJoin = false },
                                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("expand_create_button")
                            ) {
                                Text("Create family vault", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedTextField(
                                value = vaultName,
                                onValueChange = { vaultName = it },
                                label = { Text("Family Vault Name (e.g., Eleanor's Archive)") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = WalnutBrown,
                                    focusedLabelColor = WalnutBrown,
                                    cursorColor = WalnutBrown
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("create_vault_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = { expandedCreate = false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel", color = WalnutBrown)
                                }
                                Button(
                                    onClick = {
                                        if (vaultName.isNotBlank()) {
                                            viewModel.createVault(vaultName)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.5f).testTag("create_submit_button")
                                ) {
                                    Text("Create", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                // Change Role Action
                TextButton(
                    onClick = { viewModel.leaveVault() },
                    modifier = Modifier.testTag("change_role_button")
                ) {
                    Text("← Reset and Change Role", color = WalnutBrown, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
