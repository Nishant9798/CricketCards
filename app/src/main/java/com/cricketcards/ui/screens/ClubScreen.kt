package com.cricketcards.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.data.ClubManager
import com.cricketcards.data.ClubMember
import com.cricketcards.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clubManager = remember { ClubManager(context) }
    val uiState by clubManager.uiState.collectAsState()

    LaunchedEffect(Unit) { clubManager.loadMyClub() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF030B0F), Color(0xFF071A12), Color(0xFF0A1628), Color(0xFF06101C))
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF607D8B))
                }
                Text("CLUBS", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = GoldAccent, letterSpacing = 3.sp)
                Spacer(modifier = Modifier.width(48.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.myClub != null) {
                // Show club details
                val club = uiState.myClub!!

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0E1A2B).copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Groups, null, modifier = Modifier.size(40.dp), tint = GoldAccent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(club.name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(club.description, fontSize = 13.sp, color = Color(0xFF78909C))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${club.members.size} members", fontSize = 12.sp, color = Color(0xFF546E7A))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Leaderboard
                Text("LEADERBOARD", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldAccent, letterSpacing = 2.sp)
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(uiState.leaderboard) { index, (_, member) ->
                        LeaderboardItem(rank = index + 1, member = member)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Leave button
                OutlinedButton(
                    onClick = { clubManager.leaveClub() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                    border = BorderStroke(1.dp, Color(0xFFEF5350).copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Leave Club", fontWeight = FontWeight.Bold)
                }

            } else {
                // No club - show create/join
                NoClubView(
                    isLoading = uiState.isLoading,
                    error = uiState.error,
                    onCreateClub = { name, desc, playerName ->
                        clubManager.createClub(name, desc, playerName)
                    },
                    onJoinClub = { clubId, playerName ->
                        clubManager.joinClub(clubId, playerName)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoClubView(
    isLoading: Boolean,
    error: String?,
    onCreateClub: (name: String, desc: String, playerName: String) -> Unit,
    onJoinClub: (clubId: String, playerName: String) -> Unit
) {
    var mode by remember { mutableStateOf<String?>(null) } // null, "create", "join"
    var clubName by remember { mutableStateOf("") }
    var clubDesc by remember { mutableStateOf("") }
    var playerName by remember { mutableStateOf("") }
    var clubId by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))
        Icon(Icons.Default.Groups, null, modifier = Modifier.size(64.dp), tint = Color(0xFF37474F))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Join or create a club", fontSize = 16.sp, color = Color(0xFF78909C))
        Text("Compete with friends on the leaderboard!", fontSize = 13.sp, color = Color(0xFF546E7A))

        Spacer(modifier = Modifier.height(32.dp))

        if (mode == null) {
            Button(
                onClick = { mode = "create" },
                modifier = Modifier.fillMaxWidth(0.8f).height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CricketGreen)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CREATE CLUB", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { mode = "join" },
                modifier = Modifier.fillMaxWidth(0.8f).height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Login, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("JOIN CLUB", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (mode == "create") {
            val textFieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldAccent,
                unfocusedBorderColor = Color(0xFF37474F),
                focusedLabelColor = GoldAccent,
                cursorColor = GoldAccent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )

            OutlinedTextField(
                value = playerName, onValueChange = { playerName = it.take(15) },
                label = { Text("Your Name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(0.85f), colors = textFieldColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = clubName, onValueChange = { clubName = it.take(20) },
                label = { Text("Club Name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(0.85f), colors = textFieldColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = clubDesc, onValueChange = { clubDesc = it.take(50) },
                label = { Text("Description (optional)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(0.85f), colors = textFieldColors
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onCreateClub(clubName, clubDesc, playerName) },
                enabled = clubName.isNotBlank() && playerName.isNotBlank() && !isLoading,
                modifier = Modifier.fillMaxWidth(0.85f).height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CricketGreen)
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("CREATE", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = { mode = null }) { Text("BACK", color = Color(0xFF78909C)) }
        }

        if (mode == "join") {
            val textFieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldAccent,
                unfocusedBorderColor = Color(0xFF37474F),
                focusedLabelColor = GoldAccent,
                cursorColor = GoldAccent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )

            OutlinedTextField(
                value = playerName, onValueChange = { playerName = it.take(15) },
                label = { Text("Your Name") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(0.85f), colors = textFieldColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = clubId, onValueChange = { clubId = it.take(30) },
                label = { Text("Club ID") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(0.85f), colors = textFieldColors
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onJoinClub(clubId, playerName) },
                enabled = clubId.isNotBlank() && playerName.isNotBlank() && !isLoading,
                modifier = Modifier.fillMaxWidth(0.85f).height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CricketGreen)
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("JOIN", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = { mode = null }) { Text("BACK", color = Color(0xFF78909C)) }
        }

        error?.let {
            Spacer(modifier = Modifier.height(12.dp))
            Text(it, color = Color(0xFFEF5350), fontSize = 13.sp)
        }
    }
}

@Composable
private fun LeaderboardItem(rank: Int, member: ClubMember) {
    val rankColor = when (rank) {
        1 -> GoldAccent
        2 -> SilverColor
        3 -> BronzeColor
        else -> Color(0xFF78909C)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1A2B).copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (rank <= 3) rankColor.copy(alpha = 0.3f) else Color(0xFF1A2A3A))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank
            Surface(
                shape = CircleShape,
                color = if (rank <= 3) rankColor.copy(alpha = 0.2f) else Color(0xFF1A2A3A),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text("#$rank", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = rankColor)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(member.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    "${member.totalGames} games • ${(member.winRate * 100).toInt()}% win rate",
                    fontSize = 11.sp, color = Color(0xFF78909C)
                )
            }

            // Stats
            Column(horizontalAlignment = Alignment.End) {
                Text("${member.wins}W", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF43A047))
                Row {
                    Text("${member.losses}L", fontSize = 11.sp, color = Color(0xFFEF5350))
                    Text(" ${member.draws}D", fontSize = 11.sp, color = Color(0xFFFFA726))
                }
            }
        }
    }
}
