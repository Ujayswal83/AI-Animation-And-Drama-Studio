package com.example.data.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.AccessoryStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.BackgroundTheme
import com.example.data.model.BgMusicPreset
import com.example.data.model.CameraAngle
import com.example.data.model.CameraMove
import com.example.data.model.CharacterAction
import com.example.data.model.CharacterAnimClip
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterRigConfig
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.CreationMode
import com.example.data.model.CustomCostumeConfig
import com.example.data.model.DialogueAudioClip
import com.example.data.model.DramaSeries
import com.example.data.model.EmotionType
import com.example.data.model.EpisodePlan
import com.example.data.model.HairStyle
import com.example.data.model.MusicClip
import com.example.data.model.PropType
import com.example.data.model.SceneCharacter
import com.example.data.model.SceneSpec
import com.example.data.model.SfxPreset
import com.example.data.model.StudioProject
import com.example.data.model.SubtitleStyle
import com.example.data.model.TimelineState
import com.example.data.model.TransitionType
import com.example.data.model.VisualMode
import com.example.data.model.VoicePreset
import com.example.data.model.WeatherEffect
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class CloudSyncMarker(
    val userId: String = "",
    val title: String = "",
    val updatedAt: Timestamp? = null
)

class FirestoreStudioRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Cloud sync requires Google Sign-In.")
    }

    private fun sanitizeDocId(rawId: String): String {
        val cleaned = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { UUID.randomUUID().toString() }
    }

    fun observeProjects(uid: String): Flow<List<StudioProject>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> doc.toStudioProjectOrNull() }
                        .sortedByDescending { it.updatedAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSeries(uid: String): Flow<List<DramaSeries>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/series"
        emitAll(
            db.collection("users").document(uid).collection("series")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> doc.toDramaSeriesOrNull() }
                        .sortedByDescending { it.updatedAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertProject(project: StudioProject): Result<Unit> {
        val docId = sanitizeDocId(project.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("projects").document(docId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            val mutableFields = mutableMapOf<String, Any?>(
                "title" to project.title.ifBlank { "Untitled" }.take(200),
                "mode" to project.mode.name,
                "visualMode" to project.visualMode.name,
                "style" to project.style.take(120),
                "language" to project.language.take(60),
                "aspectRatio" to project.aspectRatio.id,
                "totalDurationSec" to project.totalDurationSec.coerceIn(0, 600),
                "prompt" to project.prompt.take(4000),
                "bgMusicPreset" to project.bgMusicPreset.id.take(40),
                "bgMusicVolume" to project.bgMusicVolume.toDouble().let { if (it.isFinite()) it else 0.35 }.coerceIn(0.0, 1.0),
                "voiceVolume" to project.voiceVolume.toDouble().let { if (it.isFinite()) it else 1.0 }.coerceIn(0.0, 1.0),
                "subtitleSizeSp" to project.subtitleSizeSp.toDouble().let { if (it.isFinite()) it else 16.0 }.coerceIn(8.0, 48.0),
                "seriesId" to project.seriesId?.take(128),
                "episodeNumber" to project.episodeNumber?.coerceIn(1, 100),
                "summary" to project.summary.take(4000),
                "scenes" to project.scenes.take(30).map { it.toFirestoreMap() },
                "timeline" to project.timeline?.toFirestoreMap(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            if (existingSnap.exists()) {
                @Suppress("UNCHECKED_CAST")
                ref.update(mutableFields as Map<String, Any>).await()
            } else {
                val createPayload = mutableFields.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        val docId = sanitizeDocId(projectId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("projects").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSeries(series: DramaSeries): Result<Unit> {
        val docId = sanitizeDocId(series.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/series/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("series").document(docId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            val mutableFields = mutableMapOf<String, Any?>(
                "title" to series.title.ifBlank { "Untitled Series" }.take(200),
                "genre" to series.genre.take(120),
                "premise" to series.premise.take(4000),
                "episodeCount" to series.episodeCount.coerceIn(0, 50),
                "visualStyle" to series.visualStyle.take(120),
                "characters" to series.characters.take(30).map { it.toFirestoreMap() },
                "episodes" to series.episodes.take(30).map { it.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            if (existingSnap.exists()) {
                @Suppress("UNCHECKED_CAST")
                ref.update(mutableFields as Map<String, Any>).await()
            } else {
                val createPayload = mutableFields.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSeries(seriesId: String): Result<Unit> {
        val docId = sanitizeDocId(seriesId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/series/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("series").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun SceneSpec.toFirestoreMap(): Map<String, Any> = mapOf(
        "sceneId" to id,
        "order" to order,
        "title" to title.take(200),
        "narration" to narration.take(1200),
        "dialogue" to dialogue.take(1200),
        "speakerName" to speakerName.take(100),
        "emotion" to emotion.id,
        "durationSec" to durationSec.coerceIn(1.0, 60.0),
        "backgroundTheme" to backgroundTheme.id,
        "accentColorHex" to accentColorHex,
        "cameraMove" to cameraMove.id,
        "cameraAngle" to cameraAngle.id,
        "shotNotes" to shotNotes.take(400),
        "lightingCue" to lightingCue.take(300),
        "transition" to transition.id,
        "showSubtitle" to showSubtitle,
        "weatherEffect" to weatherEffect.id,
        "sfxPreset" to sfxPreset.id,
        "sfxVolume" to sfxVolume.toDouble().coerceIn(0.0, 1.0),
        "voicePreset" to voicePreset.id,
        "subtitleStyle" to subtitleStyle.id,
        "prop" to prop.id,
        "characters" to characters.take(10).map { ch ->
            mapOf(
                "charId" to ch.id,
                "name" to ch.name,
                "shape" to ch.shape.id,
                "colorHex" to ch.colorHex,
                "secondaryColorHex" to ch.secondaryColorHex,
                "x" to ch.x.toDouble(),
                "y" to ch.y.toDouble(),
                "scale" to ch.scale.toDouble(),
                "action" to ch.action.id,
                "emotion" to ch.emotion.id,
                "clothingStyle" to ch.clothingStyle.id,
                "hairStyle" to ch.hairStyle.id,
                "hairColorHex" to ch.hairColorHex,
                "skinToneHex" to ch.skinToneHex,
                "accessory" to ch.accessory.id,
                "rig" to ch.rig.toFirestoreMap(),
                "costume" to ch.costume.toFirestoreMap()
            )
        }
    )

    private fun TimelineState.toFirestoreMap(): Map<String, Any> = mapOf(
        "charTrackHidden" to charTrackHidden,
        "charTrackLocked" to charTrackLocked,
        "dialogueTrackMuted" to dialogueTrackMuted,
        "dialogueTrackLocked" to dialogueTrackLocked,
        "musicTrackMuted" to musicTrackMuted,
        "musicTrackLocked" to musicTrackLocked,
        "snapToGrid" to snapToGrid,
        "characterClips" to characterClips.take(60).map { c ->
            mapOf(
                "clipId" to c.id,
                "characterId" to c.characterId,
                "characterName" to c.characterName,
                "sceneId" to c.sceneId,
                "startSec" to c.startSec.toDouble(),
                "durationSec" to c.durationSec.toDouble(),
                "action" to c.action.id,
                "emotion" to c.emotion.id,
                "colorHex" to c.colorHex,
                "speed" to c.speed.toDouble()
            )
        },
        "dialogueClips" to dialogueClips.take(60).map { d ->
            mapOf(
                "clipId" to d.id,
                "sceneId" to d.sceneId,
                "label" to d.label,
                "audioPath" to d.audioPath,
                "startSec" to d.startSec.toDouble(),
                "durationSec" to d.durationSec.toDouble(),
                "trimStartSec" to d.trimStartSec.toDouble(),
                "volume" to d.volume.toDouble(),
                "muted" to d.muted,
                "sourceLabel" to d.sourceLabel
            )
        },
        "musicClips" to musicClips.take(30).map { m ->
            mapOf(
                "clipId" to m.id,
                "label" to m.label,
                "preset" to m.preset.id,
                "startSec" to m.startSec.toDouble(),
                "durationSec" to m.durationSec.toDouble(),
                "volume" to m.volume.toDouble(),
                "fadeInSec" to m.fadeInSec.toDouble(),
                "fadeOutSec" to m.fadeOutSec.toDouble(),
                "loop" to m.loop,
                "muted" to m.muted
            )
        }
    )

    private fun CharacterBibleEntry.toFirestoreMap(): Map<String, Any> = mapOf(
        "charId" to id,
        "name" to name,
        "role" to role,
        "personality" to personality,
        "relationship" to relationship,
        "shape" to shape.id,
        "primaryColorHex" to primaryColorHex,
        "secondaryColorHex" to secondaryColorHex,
        "voiceStyle" to voiceStyle,
        "clothingStyle" to clothingStyle.id,
        "hairStyle" to hairStyle.id,
        "hairColorHex" to hairColorHex,
        "skinToneHex" to skinToneHex,
        "accessory" to accessory.id,
        "defaultExpression" to defaultExpression.id,
        "heightScale" to heightScale.toDouble(),
        "voicePreset" to voicePreset.id,
        "rig" to rig.toFirestoreMap(),
        "costume" to costume.toFirestoreMap()
    )

    private fun EpisodePlan.toFirestoreMap(): Map<String, Any> = buildMap {
        put("episodeNumber", episodeNumber)
        put("title", title)
        put("outline", outline)
        put("continuitySummary", continuitySummary)
        if (!linkedProjectId.isNullOrBlank()) put("linkedProjectId", linkedProjectId)
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toStudioProjectOrNull(): StudioProject? {
        return runCatching {
            val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
            val scenesList = (data["scenes"] as? List<*>)?.mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                val chars = (m["characters"] as? List<*>)?.mapNotNull { ci ->
                    val cm = ci as? Map<*, *> ?: return@mapNotNull null
                    SceneCharacter(
                        id = cm["charId"] as? String ?: UUID.randomUUID().toString(),
                        name = cm["name"] as? String ?: "চরিত্র",
                        shape = CharacterShape.fromId(cm["shape"] as? String ?: "human"),
                        colorHex = cm["colorHex"] as? String ?: "#22D3EE",
                        secondaryColorHex = cm["secondaryColorHex"] as? String ?: "#F59E0B",
                        x = (cm["x"] as? Number)?.toFloat() ?: 0.5f,
                        y = (cm["y"] as? Number)?.toFloat() ?: 0.68f,
                        scale = (cm["scale"] as? Number)?.toFloat() ?: 1.0f,
                        action = CharacterAction.fromId(cm["action"] as? String ?: "idle"),
                        emotion = EmotionType.fromId(cm["emotion"] as? String ?: "calm"),
                        clothingStyle = ClothingStyle.fromId(cm["clothingStyle"] as? String ?: "casual"),
                        hairStyle = HairStyle.fromId(cm["hairStyle"] as? String ?: "short"),
                        hairColorHex = cm["hairColorHex"] as? String ?: "#1E1B4B",
                        skinToneHex = cm["skinToneHex"] as? String ?: "#FDE68A",
                        accessory = AccessoryStyle.fromId(cm["accessory"] as? String ?: "none"),
                        rig = CharacterRigConfig.fromMap(cm["rig"] as? Map<*, *>),
                        costume = CustomCostumeConfig.fromMap(cm["costume"] as? Map<*, *>)
                    )
                }.orEmpty()
                SceneSpec(
                    id = m["sceneId"] as? String ?: UUID.randomUUID().toString(),
                    order = (m["order"] as? Number)?.toInt() ?: 1,
                    title = m["title"] as? String ?: "দৃশ্য",
                    narration = m["narration"] as? String ?: "",
                    dialogue = m["dialogue"] as? String ?: "",
                    speakerName = m["speakerName"] as? String ?: "",
                    emotion = EmotionType.fromId(m["emotion"] as? String ?: "calm"),
                    durationSec = (m["durationSec"] as? Number)?.toDouble() ?: 5.0,
                    backgroundTheme = BackgroundTheme.fromId(m["backgroundTheme"] as? String ?: "night_city"),
                    accentColorHex = m["accentColorHex"] as? String ?: "#22D3EE",
                    cameraMove = CameraMove.fromId(m["cameraMove"] as? String ?: "zoom_in"),
                    cameraAngle = CameraAngle.fromId(m["cameraAngle"] as? String ?: "medium_shot"),
                    shotNotes = m["shotNotes"] as? String ?: "",
                    lightingCue = m["lightingCue"] as? String ?: "",
                    transition = TransitionType.fromId(m["transition"] as? String ?: "fade"),
                    showSubtitle = m["showSubtitle"] as? Boolean ?: true,
                    weatherEffect = WeatherEffect.fromId(m["weatherEffect"] as? String ?: "none"),
                    sfxPreset = SfxPreset.fromId(m["sfxPreset"] as? String ?: "none"),
                    sfxVolume = (m["sfxVolume"] as? Number)?.toFloat()?.coerceIn(0f, 1f) ?: 0.55f,
                    voicePreset = VoicePreset.fromId(m["voicePreset"] as? String ?: "natural"),
                    subtitleStyle = SubtitleStyle.fromId(m["subtitleStyle"] as? String ?: "classic"),
                    prop = PropType.fromId(m["prop"] as? String ?: "none"),
                    characters = chars
                )
            }.orEmpty().sortedBy { it.order }

            val tlMap = data["timeline"] as? Map<*, *>
            val timeline = tlMap?.let { tm ->
                val charClips = (tm["characterClips"] as? List<*>)?.mapNotNull { item ->
                    val cm = item as? Map<*, *> ?: return@mapNotNull null
                    CharacterAnimClip(
                        id = cm["clipId"] as? String ?: UUID.randomUUID().toString(),
                        characterId = cm["characterId"] as? String ?: "",
                        characterName = cm["characterName"] as? String ?: "চরিত্র",
                        sceneId = cm["sceneId"] as? String ?: "",
                        startSec = (cm["startSec"] as? Number)?.toFloat() ?: 0f,
                        durationSec = (cm["durationSec"] as? Number)?.toFloat() ?: 3f,
                        action = CharacterAction.fromId(cm["action"] as? String ?: "talk"),
                        emotion = EmotionType.fromId(cm["emotion"] as? String ?: "calm"),
                        colorHex = cm["colorHex"] as? String ?: "#A855F7",
                        speed = (cm["speed"] as? Number)?.toFloat() ?: 1f
                    )
                }.orEmpty()
                val dlgClips = (tm["dialogueClips"] as? List<*>)?.mapNotNull { item ->
                    val dm = item as? Map<*, *> ?: return@mapNotNull null
                    val ap = dm["audioPath"] as? String ?: return@mapNotNull null
                    DialogueAudioClip(
                        id = dm["clipId"] as? String ?: UUID.randomUUID().toString(),
                        sceneId = dm["sceneId"] as? String ?: "",
                        label = dm["label"] as? String ?: "সংলাপ",
                        audioPath = ap,
                        startSec = (dm["startSec"] as? Number)?.toFloat() ?: 0f,
                        durationSec = (dm["durationSec"] as? Number)?.toFloat() ?: 3f,
                        trimStartSec = (dm["trimStartSec"] as? Number)?.toFloat() ?: 0f,
                        volume = (dm["volume"] as? Number)?.toFloat() ?: 1f,
                        muted = dm["muted"] as? Boolean ?: false,
                        sourceLabel = dm["sourceLabel"] as? String ?: ""
                    )
                }.orEmpty()
                val musClips = (tm["musicClips"] as? List<*>)?.mapNotNull { item ->
                    val mm = item as? Map<*, *> ?: return@mapNotNull null
                    MusicClip(
                        id = mm["clipId"] as? String ?: UUID.randomUUID().toString(),
                        label = mm["label"] as? String ?: "মিউজিক",
                        preset = BgMusicPreset.fromId(mm["preset"] as? String ?: "calm"),
                        startSec = (mm["startSec"] as? Number)?.toFloat() ?: 0f,
                        durationSec = (mm["durationSec"] as? Number)?.toFloat() ?: 6f,
                        volume = (mm["volume"] as? Number)?.toFloat() ?: 0.25f,
                        fadeInSec = (mm["fadeInSec"] as? Number)?.toFloat() ?: 0.5f,
                        fadeOutSec = (mm["fadeOutSec"] as? Number)?.toFloat() ?: 0.8f,
                        loop = mm["loop"] as? Boolean ?: true,
                        muted = mm["muted"] as? Boolean ?: false
                    )
                }.orEmpty()
                TimelineState(
                    characterClips = charClips,
                    dialogueClips = dlgClips,
                    musicClips = musClips,
                    charTrackHidden = tm["charTrackHidden"] as? Boolean ?: false,
                    charTrackLocked = tm["charTrackLocked"] as? Boolean ?: false,
                    dialogueTrackMuted = tm["dialogueTrackMuted"] as? Boolean ?: false,
                    dialogueTrackLocked = tm["dialogueTrackLocked"] as? Boolean ?: false,
                    musicTrackMuted = tm["musicTrackMuted"] as? Boolean ?: false,
                    musicTrackLocked = tm["musicTrackLocked"] as? Boolean ?: false,
                    snapToGrid = tm["snapToGrid"] as? Boolean ?: true
                )
            }

            val updatedTs = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
            val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: updatedTs
            StudioProject(
                id = id,
                title = data["title"] as? String ?: "প্রজেক্ট",
                mode = CreationMode.entries.firstOrNull { it.name == data["mode"] as? String } ?: CreationMode.PROMPT,
                visualMode = VisualMode.entries.firstOrNull { it.name == data["visualMode"] as? String } ?: VisualMode.MODE_2D,
                style = data["style"] as? String ?: "কার্টুন",
                language = data["language"] as? String ?: "বাংলা",
                aspectRatio = AspectRatioOption.fromId(data["aspectRatio"] as? String ?: "9:16"),
                totalDurationSec = (data["totalDurationSec"] as? Number)?.toInt() ?: 15,
                prompt = data["prompt"] as? String ?: "",
                bgMusicPreset = BgMusicPreset.fromId(data["bgMusicPreset"] as? String ?: "calm"),
                bgMusicVolume = (data["bgMusicVolume"] as? Number)?.toFloat() ?: 0.25f,
                voiceVolume = (data["voiceVolume"] as? Number)?.toFloat() ?: 1f,
                subtitleSizeSp = (data["subtitleSizeSp"] as? Number)?.toFloat() ?: 18f,
                seriesId = data["seriesId"] as? String,
                episodeNumber = (data["episodeNumber"] as? Number)?.toInt(),
                summary = data["summary"] as? String ?: "",
                scenes = scenesList,
                timeline = timeline,
                createdAt = createdTs,
                updatedAt = updatedTs
            )
        }.getOrNull()
    }

    private fun DocumentSnapshot.toDramaSeriesOrNull(): DramaSeries? {
        return runCatching {
            val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
            val chars = (data["characters"] as? List<*>)?.mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                CharacterBibleEntry(
                    id = m["charId"] as? String ?: UUID.randomUUID().toString(),
                    name = m["name"] as? String ?: "চরিত্র",
                    role = m["role"] as? String ?: "",
                    personality = m["personality"] as? String ?: "",
                    relationship = m["relationship"] as? String ?: "",
                    shape = CharacterShape.fromId(m["shape"] as? String ?: "human"),
                    primaryColorHex = m["primaryColorHex"] as? String ?: "#22D3EE",
                    secondaryColorHex = m["secondaryColorHex"] as? String ?: "#F59E0B",
                    voiceStyle = m["voiceStyle"] as? String ?: "স্বাভাবিক ও উষ্ণ",
                    clothingStyle = ClothingStyle.fromId(m["clothingStyle"] as? String ?: "casual"),
                    hairStyle = HairStyle.fromId(m["hairStyle"] as? String ?: "short"),
                    hairColorHex = m["hairColorHex"] as? String ?: "#1E1B4B",
                    skinToneHex = m["skinToneHex"] as? String ?: "#FDE68A",
                    accessory = AccessoryStyle.fromId(m["accessory"] as? String ?: "none"),
                    defaultExpression = EmotionType.fromId(m["defaultExpression"] as? String ?: "calm"),
                    heightScale = (m["heightScale"] as? Number)?.toFloat() ?: 1f,
                    voicePreset = VoicePreset.fromId(m["voicePreset"] as? String ?: "natural"),
                    rig = CharacterRigConfig.fromMap(m["rig"] as? Map<*, *>),
                    costume = CustomCostumeConfig.fromMap(m["costume"] as? Map<*, *>)
                )
            }.orEmpty()
            val eps = (data["episodes"] as? List<*>)?.mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                EpisodePlan(
                    episodeNumber = (m["episodeNumber"] as? Number)?.toInt() ?: 1,
                    title = m["title"] as? String ?: "পর্ব",
                    outline = m["outline"] as? String ?: "",
                    continuitySummary = m["continuitySummary"] as? String ?: "",
                    linkedProjectId = m["linkedProjectId"] as? String
                )
            }.orEmpty().sortedBy { it.episodeNumber }
            val updatedTs = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
            val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: updatedTs
            DramaSeries(
                id = id,
                title = data["title"] as? String ?: "ড্রামা সিরিজ",
                genre = data["genre"] as? String ?: "",
                premise = data["premise"] as? String ?: "",
                episodeCount = (data["episodeCount"] as? Number)?.toInt() ?: eps.size,
                visualStyle = data["visualStyle"] as? String ?: "কার্টুন",
                characters = chars,
                episodes = eps,
                createdAt = createdTs,
                updatedAt = updatedTs
            )
        }.getOrNull()
    }
}
