package game.shadowknight.ir.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import game.shadowknight.ir.audio.ShadowSfx
import game.shadowknight.ir.data.CloudRoomRepository
import game.shadowknight.ir.data.GameRoomSlot
import game.shadowknight.ir.data.SaveState
import game.shadowknight.ir.data.SaveStore
import game.shadowknight.ir.data.WorldCatalog
import game.shadowknight.ir.engine.BitmapBank
import game.shadowknight.ir.ui.theme.AshMuted
import game.shadowknight.ir.ui.theme.DisplayFontFamily
import game.shadowknight.ir.ui.theme.MoonlitWhite
import game.shadowknight.ir.ui.theme.ObsidianVoid

private enum class AppRoute { TITLE, ROOMS, CHAMBERS, VILLAGE, MAP, COMBAT }

@Composable
fun ShadowKnightApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sfx = remember { ShadowSfx().apply { enabled = true; volume = 0.85f } }

    val firebaseAuth = remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        }.getOrNull()
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(firebaseAuth?.currentUser) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var offlineGateDismissed by remember { mutableStateOf(false) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth?.addAuthStateListener(listener)
        sfx.startAmbient()
        onDispose {
            firebaseAuth?.removeAuthStateListener(listener)
            sfx.release()
        }
    }

    LaunchedEffect(context) {
        withContext(Dispatchers.IO) {
            BitmapBank.preloadAll(context.resources)
        }
    }

    LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null && firebaseAuth.currentUser == null) {
            GoogleAuthHelper.attemptSilentSignIn(context)
        }
    }

    fun triggerInteractiveSignIn() {
        sfx.playClick()
        authError = null
        authLoading = true
        scope.launch {
            val res = GoogleAuthHelper.signInInteractive(context)
            authLoading = false
            res.onFailure { err ->
                authError = when {
                    err is GetCredentialCancellationException -> "ورود لغو شد؛ می‌توانید دوباره تلاش کنید."
                    err.message?.contains("NoCredentialException") == true ->
                        "حساب گوگل یافت نشد. با اکانت گوگل وارد شوید یا آفلاین ادامه دهید."
                    else -> "ورود با گوگل انجام نشد. لطفاً دوباره امتحان کنید یا آفلاین ادامه دهید."
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            val isPortrait = maxHeight > maxWidth * 1.15f
            val user = currentUser

            if (user == null && !offlineGateDismissed) {
                CloudAuthGateScreen(
                    isLoading = authLoading,
                    errorMessage = authError,
                    onSignInClick = { triggerInteractiveSignIn() },
                    onContinueOffline = {
                        sfx.playClick()
                        authError = null
                        offlineGateDismissed = true
                    }
                )
            } else {
                key(user?.uid ?: "offline_local") {
                    AuthenticatedShadowKnightApp(
                        user = user,
                        sfx = sfx,
                        onRequestSignIn = { triggerInteractiveSignIn() },
                        onSignOut = {
                            scope.launch {
                                GoogleAuthHelper.signOut(context)
                                offlineGateDismissed = false
                            }
                        }
                    )
                }
            }

            // Gentle rotate-to-landscape guard on narrow portrait windows
            if (isPortrait) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianVoid.copy(alpha = 0.96f))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "گوشی را افقی بگیرید",
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplayFontFamily),
                            color = MoonlitWhite,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "برای تجربه‌ی کامل «شوالیه‌ی سایه»، صفحه را در حالت افقی نگه دارید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShadowKnightApp(
    user: FirebaseUser?,
    sfx: ShadowSfx,
    onRequestSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { SaveStore(context) }
    val cloudRepo = remember(context, user?.uid) {
        if (user != null) CloudRoomRepository(context) else null
    }

    var rooms by remember { mutableStateOf(store.loadRooms()) }
    var cloudSynced by remember { mutableStateOf(false) }
    var activeRoomId by remember { mutableStateOf<String?>(null) }
    var route by remember { mutableStateOf(AppRoute.TITLE) }
    var activeStageId by remember { mutableStateOf("china_meadow") }
    var stageRunNonce by remember { mutableIntStateOf(0) }
    var activeCutscene by remember { mutableStateOf<CutsceneKind?>(null) }
    var postCutsceneAction by remember { mutableStateOf<() -> Unit>({}) }
    var seenChapterIntros by remember { mutableStateOf(setOf<String>()) }

    // Migrate any pre-existing offline rooms once, then listen to real-time Firestore cloud updates (ONLY when signed in)
    LaunchedEffect(user?.uid) {
        val uid = user?.uid ?: return@LaunchedEffect
        val repo = cloudRepo ?: return@LaunchedEffect
        val localExisting = withContext(Dispatchers.IO) { store.loadRooms() }
        if (localExisting.isNotEmpty()) {
            repo.uploadLocalRoomsIfMissing(localExisting)
        }
        repo.observeRooms(uid)
            .catch { cloudSynced = false }
            .collect { remoteRooms ->
                cloudSynced = true
                rooms = remoteRooms
                withContext(Dispatchers.IO) { store.replaceAllRooms(remoteRooms) }
            }
    }

    val activeRoom: GameRoomSlot? = rooms.firstOrNull { it.id == activeRoomId }
    val save: SaveState = activeRoom?.save ?: SaveState()

    fun persist(newSave: SaveState) {
        val roomId = activeRoomId ?: return
        val roomName = rooms.firstOrNull { it.id == roomId }?.name ?: "اتاق سایه"
        rooms = store.saveRoom(roomId, newSave)
        cloudRepo?.let { repo ->
            scope.launch { repo.saveRoom(roomId, roomName, newSave) }
        }
    }

    fun enterRoom(room: GameRoomSlot) {
        activeRoomId = room.id
        seenChapterIntros = emptySet()
        if (!room.save.introSeen) {
            val updatedSave = room.save.copy(introSeen = true)
            rooms = store.saveRoom(room.id, updatedSave)
            cloudRepo?.let { repo ->
                scope.launch { repo.saveRoom(room.id, room.name, updatedSave) }
            }
            activeCutscene = CutsceneKind.OpeningTheft
            postCutsceneAction = { route = AppRoute.VILLAGE }
        } else {
            route = AppRoute.VILLAGE
        }
    }

    fun launchStage(stageId: String) {
        val storyCutscene: Pair<String, CutsceneKind>? = when (stageId) {
            "china_meadow" -> "realm_china" to CutsceneKind.ChapterIntro("realm_china")
            "china_cavern" -> "china_mid" to CutsceneKind.StoryInterlude("china_mid")
            "china_shrine" -> "boss_klaus" to CutsceneKind.StoryInterlude("boss_klaus")
            "india_dunes" -> "realm_india" to CutsceneKind.ChapterIntro("realm_india")
            "india_catacombs" -> "india_mid" to CutsceneKind.StoryInterlude("india_mid")
            "india_vault" -> "boss_rukhmini" to CutsceneKind.StoryInterlude("boss_rukhmini")
            "islands_harbor" -> "realm_islands" to CutsceneKind.ChapterIntro("realm_islands")
            "islands_bridge" -> "islands_mid" to CutsceneKind.StoryInterlude("islands_mid")
            "islands_peak" -> "boss_kyle" to CutsceneKind.StoryInterlude("boss_kyle")
            "tikal_jungle" -> "realm_castle" to CutsceneKind.ChapterIntro("realm_castle")
            "volcano_temple" -> "castle_mid" to CutsceneKind.StoryInterlude("castle_mid")
            "castle_keep" -> "boss_alfred" to CutsceneKind.StoryInterlude("boss_alfred")
            "dungeon_cursed_forest" -> "realm_dungeons" to CutsceneKind.ChapterIntro("realm_dungeons")
            "dungeon_sunken_crypt" -> "dungeon_crypt" to CutsceneKind.StoryInterlude("dungeon_crypt")
            "dungeon_frost_citadel" -> "dungeon_frost" to CutsceneKind.StoryInterlude("dungeon_frost")
            "dungeon_abyss_labyrinth" -> "dungeon_abyss" to CutsceneKind.StoryInterlude("dungeon_abyss")
            "trial_blades" -> "realm_trials" to CutsceneKind.ChapterIntro("realm_trials")
            "trial_rivals" -> "trial_rivals" to CutsceneKind.StoryInterlude("trial_rivals")
            "trial_monarch" -> "trial_monarch" to CutsceneKind.StoryInterlude("trial_monarch")
            else -> null
        }
        if (storyCutscene != null && stageId !in save.clearedStages && storyCutscene.first !in seenChapterIntros) {
            seenChapterIntros = seenChapterIntros + storyCutscene.first
            activeCutscene = storyCutscene.second
            postCutsceneAction = {
                activeStageId = stageId
                stageRunNonce++
                route = AppRoute.COMBAT
            }
        } else {
            activeStageId = stageId
            stageRunNonce++
            route = AppRoute.COMBAT
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (route) {
            AppRoute.TITLE -> TitleScreen(
                onOpenRooms = {
                    sfx.playClick()
                    route = AppRoute.ROOMS
                }
            )

            AppRoute.ROOMS -> GameRoomsScreen(
                rooms = rooms,
                sfx = sfx,
                isSignedIn = user != null,
                cloudSynced = cloudSynced,
                accountLabel = user?.displayName ?: user?.email ?: "حالت آفلاین",
                onCreateRoom = { rawName ->
                    val created = store.createRoom(rawName)
                    rooms = store.loadRooms()
                    cloudRepo?.let { repo ->
                        scope.launch { repo.saveRoom(created.id, created.name, created.save) }
                    }
                    enterRoom(created)
                },
                onEnterRoom = { slot -> enterRoom(slot) },
                onRenameRoom = { id, newName ->
                    rooms = store.renameRoom(id, newName)
                    cloudRepo?.let { repo ->
                        scope.launch { repo.renameRoom(id, newName) }
                    }
                },
                onDeleteRoom = { id ->
                    if (activeRoomId == id) activeRoomId = null
                    rooms = store.deleteRoom(id)
                    cloudRepo?.let { repo ->
                        scope.launch { repo.deleteRoom(id) }
                    }
                },
                onSignInClick = onRequestSignIn,
                onSignOut = onSignOut,
                onBack = {
                    sfx.playClick()
                    route = AppRoute.TITLE
                }
            )

                AppRoute.CHAMBERS -> ChambersHubScreen(
                    save = save,
                    sfx = sfx,
                    onUpdateSave = { persist(it) },
                    onStartTowerFloor = { floor ->
                        activeStageId = "tower_floor_$floor"
                        stageRunNonce++
                        route = AppRoute.COMBAT
                    },
                    onEnterVillage = { route = AppRoute.VILLAGE },
                    onReplayCutscene = { kind ->
                        activeCutscene = kind
                        postCutsceneAction = { route = AppRoute.CHAMBERS }
                    },
                    onBack = { route = AppRoute.VILLAGE }
                )

                AppRoute.VILLAGE -> VillageHubScreen(
                    roomName = activeRoom?.name ?: "اتاق سایه",
                    save = save,
                    sfx = sfx,
                    onUpdateSave = { persist(it) },
                    onOpenMap = { route = AppRoute.MAP },
                    onQuickPlayNext = {
                        val next = WorldCatalog.nextRecommendedStageId(save)
                        if (next == "shadow_altar") {
                            activeCutscene = CutsceneKind.ShadowArmyEnding
                            postCutsceneAction = {
                                persist(save.copy(endingSeen = true))
                                route = AppRoute.VILLAGE
                            }
                        } else {
                            launchStage(next)
                        }
                    },
                    onOpenChambers = { route = AppRoute.CHAMBERS },
                    onSwitchRooms = { route = AppRoute.ROOMS }
                )

                AppRoute.MAP -> WorldMapScreen(
                    save = save,
                    onSelectStage = { id ->
                        sfx.playPortal()
                        launchStage(id)
                    },
                    onEnterAltar = {
                        sfx.playPortal()
                        activeCutscene = CutsceneKind.ShadowArmyEnding
                        postCutsceneAction = {
                            persist(save.copy(endingSeen = true))
                            route = AppRoute.VILLAGE
                        }
                    },
                    onBackToVillage = {
                        sfx.playClick()
                        route = AppRoute.VILLAGE
                    }
                )

                AppRoute.COMBAT -> {
                    val stage = WorldCatalog.stageById(activeStageId)
                    key(activeStageId, stageRunNonce) {
                        CombatScreen(
                            stage = stage,
                            save = save,
                            sfx = sfx,
                            onApplyStatChoice = { choice ->
                                persist(save.applyStatChoice(choice))
                            },
                            onStageFinished = { res ->
                                var updated = save
                                    .gainExp(res.expGained)
                                    .mergeCapturedShadows(res.newlyCapturedShadows)
                                    .copy(
                                        soulShards = save.soulShards + res.shardsGained,
                                        potions = (save.potions - res.potionsUsed + res.potionsFound).coerceAtLeast(0),
                                        openedChests = save.openedChests + res.newlyOpenedChests
                                    )
                                val isTower = res.stageId.startsWith("tower_floor_")
                                if (res.victory) {
                                    if (isTower) {
                                        val floorNum = res.stageId.removePrefix("tower_floor_").toIntOrNull() ?: 1
                                        if (floorNum > updated.bestTowerFloor) {
                                            updated = updated.copy(bestTowerFloor = floorNum)
                                        }
                                    } else {
                                        updated = updated.copy(clearedStages = updated.clearedStages + res.stageId)
                                    }
                                }
                                val reward = res.rewardRelic
                                if (res.victory && reward != null) {
                                    updated = updated.copy(
                                        unlockedRelics = updated.unlockedRelics + reward,
                                        activeRelic = reward
                                    )
                                    persist(updated)
                                    activeCutscene = CutsceneKind.RelicFound(reward)
                                    postCutsceneAction = {
                                        if (updated.hasAllFourRelics && !updated.endingSeen) {
                                            activeCutscene = CutsceneKind.ShadowArmyEnding
                                            postCutsceneAction = {
                                                persist(updated.copy(endingSeen = true))
                                                route = AppRoute.VILLAGE
                                            }
                                        } else {
                                            route = AppRoute.MAP
                                        }
                                    }
                                } else {
                                    persist(updated)
                                    route = when {
                                        isTower -> AppRoute.CHAMBERS
                                        res.victory -> AppRoute.MAP
                                        else -> AppRoute.VILLAGE
                                    }
                                }
                            },
                            onExitToVillage = { route = AppRoute.VILLAGE },
                            onRestartStage = { stageRunNonce++ }
                        )
                    }
                }
            }

            // Cutscene overlay
            activeCutscene?.let { kind ->
                CutsceneOverlay(
                    kind = kind,
                    largeText = false,
                    sfx = sfx,
                    onDone = {
                        sfx.playClick()
                        val next = postCutsceneAction
                        activeCutscene = null
                        postCutsceneAction = {}
                        next()
                    }
                )
            }
    }
}
