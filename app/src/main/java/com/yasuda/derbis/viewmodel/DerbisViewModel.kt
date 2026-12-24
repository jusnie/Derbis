package com.yasuda.derbis.viewmodel

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import java.util.Locale
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.yasuda.derbis.BuildConfig
import com.yasuda.derbis.data.AppUpdateRepository
import com.yasuda.derbis.data.collections.isPersonalCollectionTrack
import com.yasuda.derbis.data.ArtistRepository
import com.yasuda.derbis.data.ChartsRepository
import com.yasuda.derbis.data.isChartArtworkPlaceholder
import com.yasuda.derbis.data.EditorialChartsRepository
import com.yasuda.derbis.data.FavoriteMembership
import com.yasuda.derbis.data.FavoritesStore
import com.yasuda.derbis.data.areAllFavoriteTracks
import com.yasuda.derbis.data.FollowedArtistsStore
import com.yasuda.derbis.data.ReleaseRadarPolicy
import com.yasuda.derbis.data.ReleaseRadarWorker
import com.yasuda.derbis.data.DerbisArtworkCache
import com.yasuda.derbis.data.DerbisBackupManager
import com.yasuda.derbis.data.PlaylistCoverCrop
import com.yasuda.derbis.data.AutomaticBackupScheduler
import com.yasuda.derbis.data.SmartOfflineScheduler
import com.yasuda.derbis.data.SmartOfflineOwnershipGate
import com.yasuda.derbis.data.VaultPreview
import com.yasuda.derbis.data.DerbisPreferences
import com.yasuda.derbis.data.ProfilePhotoStore
import com.yasuda.derbis.data.LyricsLatencyProfiles
import com.yasuda.derbis.domain.DerbisCustomTheme
import com.yasuda.derbis.domain.DerbisCustomThemes
import com.yasuda.derbis.domain.DerbisHomeStudioSettings
import com.yasuda.derbis.domain.DerbisMiniPlayerStudioSettings
import com.yasuda.derbis.domain.DerbisNavigationStudioSettings
import com.yasuda.derbis.domain.DerbisTabBarConfig
import com.yasuda.derbis.domain.DerbisYtMusicPairing
import com.yasuda.derbis.domain.DerbisLyricsStudioSettings
import com.yasuda.derbis.data.DerbisHomeSnapshotCache
import com.yasuda.derbis.data.EXPLORE_DISCOVERY_CACHE_TTL_MS
import com.yasuda.derbis.data.DerbisStartupCatalog
import com.yasuda.derbis.data.HomeInteractionGate
import com.yasuda.derbis.data.HomeOfflinePolicy
import com.yasuda.derbis.data.HomeRefreshStability
import com.yasuda.derbis.data.HomeSectionMergeResult
import com.yasuda.derbis.data.HomeStartupWorkPlan
import com.yasuda.derbis.data.HomeStartupWorkPolicy
import com.yasuda.derbis.data.StartupPlaybackWarmPolicy
import com.yasuda.derbis.data.DerbisSmartMusicProfileStore
import com.yasuda.derbis.data.SmartOrbitStore
import com.yasuda.derbis.data.ArtworkPaletteCache
import com.yasuda.derbis.data.ListeningPulseStore
import com.yasuda.derbis.data.OfficialArtworkRepository
import com.yasuda.derbis.data.credits.TrackCredits
import com.yasuda.derbis.data.credits.TrackCreditsRepository
import com.yasuda.derbis.data.LyricsRepository
import com.yasuda.derbis.data.PlaybackResolver
import com.yasuda.derbis.data.NewPipeRuntime
import com.yasuda.derbis.data.PlaybackSourceIdentity
import com.yasuda.derbis.data.preserveEditorialArtwork
import com.yasuda.derbis.data.ReturnYoutubeDislikeRepository
import com.yasuda.derbis.data.ReturnYoutubeDislikeResult
import com.yasuda.derbis.data.YoutubeCommentsRepository
import com.yasuda.derbis.data.YoutubeCommentsResult
import com.yasuda.derbis.data.SponsorBlockRepository
import com.yasuda.derbis.data.SpeedDialStore
import com.yasuda.derbis.data.TrackPayloadCodec
import com.yasuda.derbis.data.YoutubeMusicRepository
import com.yasuda.derbis.data.YoutubeMusicRadioPage
import com.yasuda.derbis.data.YoutubeMusicWatchTrack
import com.yasuda.derbis.data.YoutubeShortsRepository
import com.yasuda.derbis.data.YoutubeShortsCache
import com.yasuda.derbis.data.isYoutubeShortTrack
import com.yasuda.derbis.data.youtubeShortsRetryDelayMs
import com.yasuda.derbis.data.DERBIS_REJECTED_ALBUM_RECOMMENDATION_SCORE
import com.yasuda.derbis.data.derbisAlbumRecommendationMatchScore
import com.yasuda.derbis.data.albumRecommendationDeduplicationKey
import com.yasuda.derbis.data.albumRecommendationSeedDeduplicationKey
import com.yasuda.derbis.data.albumRecommendationTextKey
import com.yasuda.derbis.data.isPlausibleYoutubeMusicAlbumTitle
import com.yasuda.derbis.data.homeAlbumHitFromTrack
import com.yasuda.derbis.data.homeAlbumArtistFromTrack
import com.yasuda.derbis.data.isCanonicalHomeAlbumHit
import com.yasuda.derbis.data.RecordingIdentityMatch
import com.yasuda.derbis.data.recordingIdentityMatch
import com.yasuda.derbis.data.local.DownloadEntity
import com.yasuda.derbis.data.local.DerbisDatabase
import com.yasuda.derbis.data.local.toTrack
import com.yasuda.derbis.domain.ArtistBiography
import com.yasuda.derbis.domain.HighQualityAudioMode
import com.yasuda.derbis.domain.HomeSection
import com.yasuda.derbis.domain.DerbisAudioQuality
import com.yasuda.derbis.domain.ArtistProfile
import com.yasuda.derbis.domain.ArtistRelease
import com.yasuda.derbis.domain.AlbumHit
import com.yasuda.derbis.domain.AlbumRecommendationSeed
import com.yasuda.derbis.domain.AlbumDetail
import com.yasuda.derbis.data.runCatchingPreservingCancellation
import com.yasuda.derbis.domain.ArtistHit
import com.yasuda.derbis.domain.BatchDownload
import com.yasuda.derbis.domain.BatchDownloadKind
import com.yasuda.derbis.domain.PlaylistHit
import com.yasuda.derbis.domain.PlaylistHitPreview
import com.yasuda.derbis.domain.resolvedWith
import com.yasuda.derbis.domain.nextInCycle
import com.yasuda.derbis.domain.batchDownloadKey
import com.yasuda.derbis.domain.batchDownloadKindOf
import com.yasuda.derbis.domain.batchDownloadProgress
import com.yasuda.derbis.domain.batchDownloadState
import com.yasuda.derbis.player.offline.work.OfflineDownloadBatchRef
import com.yasuda.derbis.domain.artistCredits
import com.yasuda.derbis.domain.artistDisplayCandidates
import com.yasuda.derbis.domain.artistIdentityKey
import com.yasuda.derbis.domain.artistIdentityMatches
import com.yasuda.derbis.domain.isArtistShelfNameEligible
import com.yasuda.derbis.domain.primaryArtistSegment
import com.yasuda.derbis.domain.ChartsCatalog
import com.yasuda.derbis.domain.DownloadedTrack
import com.yasuda.derbis.domain.ExploreCatalog
import com.yasuda.derbis.domain.ExploreCategory
import com.yasuda.derbis.update.AUTO_UPDATE_CHECK_INTERVAL_MS
import com.yasuda.derbis.ui.i18n.DerbisStrings
import com.yasuda.derbis.ui.i18n.smartOfflineCopy
import com.yasuda.derbis.ui.i18n.DerbisLiveRadioCatalog
import com.yasuda.derbis.ui.i18n.playlistImportFailureMessage
import com.yasuda.derbis.ui.i18n.playlistImportHubCopy
import com.yasuda.derbis.data.playlistimport.toImportIdentity
import com.yasuda.derbis.ui.i18n.playlistImportSuccessMessage
import com.yasuda.derbis.ui.i18n.bulkLinkCaptureCopy
import com.yasuda.derbis.ui.i18n.playlistProCopy
import com.yasuda.derbis.domain.ExploreZone
import com.yasuda.derbis.domain.ArtistExclusions
import com.yasuda.derbis.domain.ExcludedArtist
import com.yasuda.derbis.domain.RecommendationFeedback
import com.yasuda.derbis.domain.RecommendationFeedbackKind
import com.yasuda.derbis.domain.FollowedArtist
import com.yasuda.derbis.domain.ForgottenFavorites
import com.yasuda.derbis.domain.DerbisAmbientSettings
import com.yasuda.derbis.domain.excludedArtistKeyOf
import com.yasuda.derbis.domain.isExcludableArtist
import com.yasuda.derbis.domain.isValidPlaylistTagName
import com.yasuda.derbis.domain.ReleaseRadarEntry
import com.yasuda.derbis.domain.SearchFilter
import com.yasuda.derbis.domain.SearchResults
import com.yasuda.derbis.domain.SimilarSongsSelector
import com.yasuda.derbis.domain.SmartMusicProfile
import com.yasuda.derbis.domain.SponsorSegment
import com.yasuda.derbis.domain.SpeedDial
import com.yasuda.derbis.domain.SpeedDialKind
import com.yasuda.derbis.domain.SpeedDialPin
import com.yasuda.derbis.domain.DerbisCanvasSource
import com.yasuda.derbis.domain.DerbisLanguageCatalog
import com.yasuda.derbis.domain.DerbisContentLocales
import com.yasuda.derbis.domain.DerbisAudioPresets
import com.yasuda.derbis.domain.DerbisAudioPreset
import com.yasuda.derbis.domain.Derbis360Experience
import com.yasuda.derbis.domain.DerbisAudioSettings
import com.yasuda.derbis.domain.PlaybackBufferSettings
import com.yasuda.derbis.domain.queuePrefetchAllowed
import com.yasuda.derbis.domain.ReplayGainMode
import com.yasuda.derbis.domain.AutoEqCatalogEntry
import com.yasuda.derbis.domain.AutoEqImporter
import com.yasuda.derbis.domain.ParametricEqProfile
import com.yasuda.derbis.domain.ParametricEqualizer
import com.yasuda.derbis.domain.ParametricProfiles
import com.yasuda.derbis.domain.DerbisAutomationSettings
import com.yasuda.derbis.domain.DerbisBackupSettings
import com.yasuda.derbis.domain.DerbisVaultStatus
import com.yasuda.derbis.domain.DerbisDownloadSettings
import com.yasuda.derbis.domain.DerbisSmartOfflineSettings
import com.yasuda.derbis.domain.DownloadOwnership
import com.yasuda.derbis.domain.shouldSkipExistingDownload
import com.yasuda.derbis.domain.DerbisInterfaceSettings
import com.yasuda.derbis.domain.DerbisLocalIntelligence
import com.yasuda.derbis.domain.DerbisTab
import com.yasuda.derbis.domain.DerbisPersonalOrbit
import com.yasuda.derbis.domain.ListenPlayPolicy
import com.yasuda.derbis.domain.ListeningSignalProfile
import com.yasuda.derbis.domain.ListeningSignalRanker
import com.yasuda.derbis.domain.RadioMixer
import com.yasuda.derbis.domain.SmartOrbitEngine
import com.yasuda.derbis.domain.SmartOrbitPool
import com.yasuda.derbis.domain.ListeningDna
import com.yasuda.derbis.domain.ListeningDnaEngine
import com.yasuda.derbis.domain.ListeningDnaPeriod
import com.yasuda.derbis.domain.DerbisMixDefaults
import com.yasuda.derbis.domain.DerbisMixKind
import com.yasuda.derbis.domain.DerbisMixRanker
import com.yasuda.derbis.domain.DerbisMixSummary
import com.yasuda.derbis.domain.buildMixCandidates
import com.yasuda.derbis.domain.mixTrackKey
import java.util.TimeZone
import com.yasuda.derbis.domain.PulseTrack
import com.yasuda.derbis.domain.ListeningPulseEngine
import com.yasuda.derbis.domain.recap.ListeningRecapPeriod
import com.yasuda.derbis.domain.recap.ListeningRecapSummary
import com.yasuda.derbis.domain.recap.TopTrackStat
import com.yasuda.derbis.domain.ListeningInsightsTrack
import com.yasuda.derbis.domain.recap.TopArtistStat
import com.yasuda.derbis.data.recap.ListeningRecapRepository
import com.yasuda.derbis.data.AutoEqCatalogRepository
import com.yasuda.derbis.domain.DerbisLocalizedDiscovery
import com.yasuda.derbis.domain.LyricsEngine
import com.yasuda.derbis.domain.LyricsTranslationState
import com.yasuda.derbis.domain.Mood
import com.yasuda.derbis.domain.MoodEngine
import com.yasuda.derbis.domain.MixLabCandidate
import com.yasuda.derbis.domain.OfflineDownloadTask
import com.yasuda.derbis.domain.Playlist
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.AiContentFilter
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.domain.YoutubeMusicVideoType
import com.yasuda.derbis.domain.VideoQualityLadder
import com.yasuda.derbis.domain.VideoQualityRung
import com.yasuda.derbis.domain.VideoQualityTarget
import com.yasuda.derbis.domain.ResolvedPlaybackManifest
import com.yasuda.derbis.domain.VideoRebufferPolicy
import com.yasuda.derbis.domain.LyricsProviderOrdering
import com.yasuda.derbis.domain.ResumePlaybackPolicy
import com.yasuda.derbis.domain.audioPartnerForAdaptiveRung
import com.yasuda.derbis.domain.hasVideoPlaybackPayload
import com.yasuda.derbis.domain.PlaybackStreamKind
import com.yasuda.derbis.domain.withSelectedVideoQuality
import com.yasuda.derbis.domain.ResonanceCommentSnippet
import com.yasuda.derbis.domain.YoutubeComment
import com.yasuda.derbis.domain.YoutubeCommentsState
import com.yasuda.derbis.domain.YoutubeEngagementState
import com.yasuda.derbis.domain.resonanceCommentsForTracks
import com.yasuda.derbis.domain.videoViewCountBonus
import com.yasuda.derbis.data.spotify.DerbisSpotifySession
import com.yasuda.derbis.feature.motion.MotionArtwork
import com.yasuda.derbis.feature.motion.MotionArtworkEngine
import com.yasuda.derbis.feature.motion.MotionArtworkIdentityKey
import com.yasuda.derbis.feature.motion.MotionTrackIdentity
import com.yasuda.derbis.feature.motion.normalizeMotionText
import com.yasuda.derbis.feature.motion.primaryMotionArtistMatches
import com.yasuda.derbis.feature.providers.CachedPlaybackProvider
import com.yasuda.derbis.feature.providers.DerbisNativePlaybackProvider
import com.yasuda.derbis.feature.providers.DerbisProviderRouter
import com.yasuda.derbis.feature.providers.MemoryCatalogProvider
import com.yasuda.derbis.data.subsonic.SubsonicClient
import com.yasuda.derbis.data.subsonic.SubsonicCredentials
import com.yasuda.derbis.data.subsonic.SubsonicFailure
import com.yasuda.derbis.data.subsonic.SubsonicResult
import com.yasuda.derbis.data.subsonic.SubsonicServerSummary
import com.yasuda.derbis.data.subsonic.SubsonicSettingsStore
import com.yasuda.derbis.data.subsonic.SubsonicTestState
import com.yasuda.derbis.feature.providers.SubsonicCatalogProvider
import com.yasuda.derbis.feature.providers.SubsonicPlaybackProvider
import com.yasuda.derbis.feature.providers.YoutubeMusicCatalogProvider
import com.yasuda.derbis.feature.search.DerbisSearchEngine
import com.yasuda.derbis.feature.search.LocalSearchAffinity
import com.yasuda.derbis.feature.search.LocalSearchCandidate
import com.yasuda.derbis.feature.search.SearchFailure
import com.yasuda.derbis.feature.search.SearchLatencyReport
import com.yasuda.derbis.feature.search.SearchSessionSnapshot
import com.yasuda.derbis.feature.search.SearchSideEffects
import com.yasuda.derbis.feature.search.YoutubeMusicSearchBackend
import com.yasuda.derbis.feature.search.isSearchableQuery
import com.yasuda.derbis.domain.PlaylistImportFailureKind
import com.yasuda.derbis.feature.dearrow.DeArrowApi
import com.yasuda.derbis.feature.dearrow.DeArrowRepository
import com.yasuda.derbis.feature.dearrow.DEARROW_VIDEO_ID_PATTERN
import com.yasuda.derbis.feature.dearrow.VideoMetadata
import com.yasuda.derbis.feature.dearrow.VideoMetadataEnhancer
import com.yasuda.derbis.feature.recognition.DerbisRecognitionCenter
import com.yasuda.derbis.feature.recognition.MusicRecognitionService
import com.yasuda.derbis.data.network.DerbisNetworkController
import com.yasuda.derbis.data.network.DerbisNetworkIntelligence
import com.yasuda.derbis.data.network.DerbisNetworkStore
import com.yasuda.derbis.data.network.DerbisNetworkTester
import com.yasuda.derbis.domain.DerbisNetworkSettings
import com.yasuda.derbis.domain.DerbisNetworkSettingsValidator
import com.yasuda.derbis.domain.DerbisNetworkTestOutcome
import com.yasuda.derbis.feature.jam.JamAction
import com.yasuda.derbis.feature.jam.JamController
import com.yasuda.derbis.feature.jam.JamGuestPermission
import com.yasuda.derbis.feature.jam.JamPlaybackSnapshot
import com.yasuda.derbis.feature.jam.JamPlaybackSync
import com.yasuda.derbis.feature.jam.JamPlayerBridge
import com.yasuda.derbis.feature.jam.JamRole
import com.yasuda.derbis.feature.jam.JamSessionState
import com.yasuda.derbis.feature.jam.JamTrack
import com.yasuda.derbis.feature.jam.JamTransportMode
import com.yasuda.derbis.feature.jam.JamUiState
import com.yasuda.derbis.feature.recognition.RecognitionCatalogMatcher
import com.yasuda.derbis.feature.recognition.RecognitionErrorKind
import com.yasuda.derbis.feature.recognition.RecognitionHistoryEntry
import com.yasuda.derbis.feature.recognition.RecognitionProjectionActivity
import com.yasuda.derbis.feature.recognition.RecognitionResult
import com.yasuda.derbis.feature.recognition.MusicRecognitionController
import com.yasuda.derbis.feature.recognition.NoOpRecognitionProvider
import com.yasuda.derbis.feature.recognition.RecognitionProvider
import com.yasuda.derbis.feature.recognition.RecognitionSearchQuery
import com.yasuda.derbis.feature.recognition.RecognitionState
import com.yasuda.derbis.feature.sharedmedia.DerbisPlaylistDecodeResult
import com.yasuda.derbis.feature.sharedmedia.DerbisPlaylistShareCodec
import com.yasuda.derbis.feature.sharedmedia.DerbisSharedTrack
import com.yasuda.derbis.feature.sharedmedia.SharedMediaKind
import com.yasuda.derbis.feature.sharedmedia.SharedMediaPreview
import com.yasuda.derbis.feature.sharedmedia.SharedMediaRequest
import com.yasuda.derbis.feature.sharedmedia.SharedMediaResolver
import com.yasuda.derbis.feature.sharedmedia.SharedMediaIntentParser
import com.yasuda.derbis.feature.radio.LIVE_RADIO_RETRY_DELAYS_MS
import com.yasuda.derbis.feature.radio.LiveRadioArtworkResolver
import com.yasuda.derbis.feature.radio.RadioRepository
import com.yasuda.derbis.feature.radio.RadioStation
import com.yasuda.derbis.feature.radio.isLiveRadio
import com.yasuda.derbis.feature.radio.liveRadioNowPlaying
import com.yasuda.derbis.feature.radio.liveRadioRetryPlan
import com.yasuda.derbis.ui.theme.DerbisThemes
import com.yasuda.derbis.ui.theme.DerbisTypographyController
import com.yasuda.derbis.widget.DerbisWidgetBridge
import com.yasuda.derbis.widget.DerbisWidgetCenter
import com.yasuda.derbis.player.AdaptivePlaybackPolicy
import com.yasuda.derbis.player.ADVANCED_PREFETCH_START_DELAY_MS
import com.yasuda.derbis.player.ADVANCED_PREFETCH_TRACK_GAP_MS
import com.yasuda.derbis.player.AdvancedPrefetchConditions
import com.yasuda.derbis.player.DerbisMediaCache
import com.yasuda.derbis.player.DerbisPlayer
import com.yasuda.derbis.player.advancedPrefetchAllowed
import com.yasuda.derbis.player.advancedPrefetchNetworkAllowed
import com.yasuda.derbis.player.ENDLESS_SCROLL_APPEND_BATCH
import com.yasuda.derbis.player.ENDLESS_SCROLL_LOOKAHEAD
import com.yasuda.derbis.player.radioTailFetchLimit
import com.yasuda.derbis.player.radioTailTargetUpcoming
import com.yasuda.derbis.player.advancedPrefetchBudgetBytes
import com.yasuda.derbis.player.advancedPrefetchTrackLimit
import com.yasuda.derbis.player.PlaybackService
import com.yasuda.derbis.player.incomingPlaybackFor
import com.yasuda.derbis.player.PlaybackSleepTimerState
import com.yasuda.derbis.player.PlaybackWarmup
import com.yasuda.derbis.player.STREAM_BUFFERING_STALL_MESSAGE
import com.yasuda.derbis.player.SponsorBlockSkipOnceTracker
import com.yasuda.derbis.player.queuePrefetchPrimeBytes
import com.yasuda.derbis.player.queue.AutoQueueTombstones
import com.yasuda.derbis.player.queue.PersistentQueueEngine
import com.yasuda.derbis.data.locallibrary.LOCAL_MEDIA_TRACK_ID_PREFIX
import com.yasuda.derbis.data.locallibrary.LocalLibraryRepository
import com.yasuda.derbis.data.locallibrary.LocalLibraryStatus
import com.yasuda.derbis.data.locallibrary.LocalScanMode
import com.yasuda.derbis.data.locallibrary.buildLocalLibraryCatalog
import com.yasuda.derbis.data.locallibrary.toLocalTrack
import com.yasuda.derbis.player.queue.QueueSpaceSummary
import com.yasuda.derbis.player.queue.PlaybackQueueSnapshot
import com.yasuda.derbis.player.queue.RadioSession
import com.yasuda.derbis.player.queue.radioMixContext
import com.yasuda.derbis.player.queue.radioRecentlyPlayed
import com.yasuda.derbis.player.queue.QueuePlaylistExport
import com.yasuda.derbis.player.queue.playbackQueueIdentity
import com.yasuda.derbis.player.queue.prepareQueuePlaylistExport
import com.yasuda.derbis.player.queue.queueTracksAfterAddLast
import com.yasuda.derbis.player.queue.queueAfterPlayNextIntent
import com.yasuda.derbis.player.offline.OfflineAudioExporter
import com.yasuda.derbis.player.offline.work.OfflineExportWorker
import com.yasuda.derbis.player.isTransientNetworkFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import timber.log.Timber
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

private const val ARTIST_PROFILE_UNAVAILABLE_ERROR = "artist_profile_unavailable"
private const val ARTIST_INITIAL_BIOGRAPHY_WAIT_MS = 250L
// A complete provider page is mixed into the persistent Endless Listening tail.
private const val RADIO_MIX_LIMIT = 30
private const val RADIO_START_TRACKS = 20
private const val RADIO_START_FETCH = 30
private const val EXPLORE_SHORTS_FEED_LIMIT = 24
private const val ONBOARDING_ARTWORK_PARALLELISM = 4
private const val ONBOARDING_ARTWORK_SEARCH_LIMIT = 12
private const val ONBOARDING_ARTWORK_ARTISTS = 3
private const val ONBOARDING_ARTWORK_ATTEMPTS = 3
private const val HOME_PULL_REFRESH_TIMEOUT_MS = 12_000L
private val ONBOARDING_TASTE_ARTISTS = mapOf(
    "gym" to listOf("Eminem", "Travis Scott", "Kendrick Lamar", "Kanye West"),
    "chill" to listOf("Billie Eilish", "Tame Impala", "Lana Del Rey", "Rex Orange County"),
    "focus" to listOf("Ludovico Einaudi", "Hans Zimmer", "Max Richter", "Ólafur Arnalds"),
    "sad" to listOf("Lewis Capaldi", "Adele", "Billie Eilish", "Sam Smith"),
    "party" to listOf("David Guetta", "Dua Lipa", "Calvin Harris", "Pitbull"),
    "rock" to listOf("Måneskin", "Imagine Dragons", "Arctic Monkeys", "Foo Fighters"),
    "electro" to listOf("Daft Punk", "Avicii", "Calvin Harris", "Martin Garrix"),
    "rnb" to listOf("The Weeknd", "SZA", "Frank Ocean", "Beyoncé")
)
private const val ONBOARDING_ARTWORK_RETRY_MS = 1_500L
private const val EXPLORE_DISCOVERY_DEEP_WARMUP_LIMIT = 6
private const val EXPLORE_EDITORIAL_MIN_TRACKS = 10
private const val SIMILAR_SONGS_DEBOUNCE_MS = 400L
private const val RELATED_CANDIDATE_CACHE_SEEDS = 6
private const val JAM_SIMILAR_SONG_SELECT_TIMEOUT_MS = 5_000L

private const val DISCOVERY_PLAYLIST_SIGNAL_LIMIT = 300
private const val DISCOVERY_SOURCE_LIMIT = 16
private const val MOTION_ARTWORK_SESSION_RETRY_DELAY_MS = 9_000L
private const val MOTION_ARTWORK_SESSION_RETRY_MAX_ATTEMPTS = 2

private const val DISCOVERY_REGIONAL_LIMIT = 30
private const val DISCOVERY_RELEASE_RADAR_LIMIT = 5
private const val DISCOVERY_ARTIST_LIMIT = 8
private const val DISCOVERY_RESOLVE_TIMEOUT_MS = 12_000L
private const val DISCOVERY_MATCH_SEARCH_LIMIT = 8
private const val DISCOVERY_MATCH_DURATION_TOLERANCE_MS = 20_000L
private const val DISCOVERY_MATCH_MIN_SCORE = 160

private const val REMOTE_PLAYLIST_TRACK_LIMIT = 150
private const val REMOTE_PLAYLIST_PREVIEW_TRACK_LIMIT = 300
private val ACTIVE_DOWNLOAD_STATES = setOf("QUEUED", "RUNNING", "PAUSED", "RETRYING")

private const val LOCAL_SEARCH_CACHE_CANDIDATE_LIMIT = 600
private const val SEARCH_LATENCY_LOG_TAG = "DerbisSearch"

private data class HomeArtistCandidate(
    val name: String,
    val browseId: String
)

private data class HomeArtistPlan(
    val languageCode: String,
    val orderedCandidates: List<HomeArtistCandidate>,
    val trustedArtistKeys: Set<String>,
    val blockedArtistKeys: Set<String>
)

private data class SamplesDiscoveryInput(
    val seeds: List<Track>,
    val preferredArtists: List<String>,
    val preferredChannelIds: List<String>
)

private data class SamplesPlaybackSession(
    val queue: PlaybackQueueSnapshot,
    val currentTrack: Track?,
    val videoMode: Boolean,
    val loopOnCompletion: Boolean,
    val wasPlaying: Boolean,
    val positionMs: Long
)

internal data class PlaybackResolveRequest(
    val id: Long,
    val startPaused: Boolean = false
)

internal fun distinctOnboardingPortraits(
    candidates: List<String>,
    otherTastes: Map<String, List<String>>
): List<String> {
    val shown = otherTastes.values.flatten().toSet()
    return candidates.filterNot { it in shown }.ifEmpty { candidates }
}

internal fun shouldStartPlaybackPaused(
    request: PlaybackResolveRequest,
    activeRequestId: Long
): Boolean = request.id == activeRequestId && request.startPaused

@Suppress("UNUSED_PARAMETER")
internal fun DerbisUiState.withExplicitPlaybackMode(videoMode: Boolean): DerbisUiState =
    // Songs only: video presentation is retired, so an explicit mode change always lands on audio.
    if (!isVideoMode && pendingVideoMode == null) this
    else copy(isVideoMode = false, pendingVideoMode = null)

internal fun releaseRadarAlbumHit(entry: ReleaseRadarEntry): AlbumHit? {
    val release = entry.release
    val browseId = release.browseId.trim()
    if (browseId.isBlank()) return null
    val artist = entry.artistName.trim().ifBlank { release.subtitle.trim() }
    return AlbumHit(
        title = release.title,
        artist = artist,
        year = release.year,
        thumbnailUrl = release.thumbnailUrl,
        query = listOf(artist, release.title).filter(String::isNotBlank).joinToString(" "),
        browseId = browseId,
        artistBrowseId = entry.artistBrowseId.trim(),
        explicit = release.explicit
    )
}

internal fun releaseRadarSearchQuery(entry: ReleaseRadarEntry): String =
    listOf(entry.release.title, entry.artistName).map(String::trim).filter(String::isNotBlank).joinToString(" ")

internal fun prioritizeNewReleasesForUser(
    releases: List<AlbumHit>,
    preferredArtists: List<String>,
    limit: Int
): List<AlbumHit> {
    if (limit <= 0) return emptyList()
    val preferences = preferredArtists
        .map { artist -> artist.trim().lowercase(java.util.Locale.ROOT) }
        .filter(String::isNotBlank)
        .distinct()
    if (preferences.isEmpty()) return releases.take(limit)
    val (matched, remaining) = releases.partition { release ->
        val artist = release.artist.trim().lowercase(java.util.Locale.ROOT)
        preferences.any { preferred ->
            artist == preferred || artist.contains(preferred) || preferred.contains(artist)
        }
    }
    return (matched + remaining)
        .distinctBy { release ->
            release.browseId.ifBlank {
                "${release.artist.lowercase(java.util.Locale.ROOT)}|${release.title.lowercase(java.util.Locale.ROOT)}"
            }
        }
        .take(limit)
}

internal fun DerbisUiState.withPublishedSamples(
    tracks: List<Track>,
    loading: Boolean = false,
    failed: Boolean = false
): DerbisUiState = copy(
    exploreSamples = tracks,
    isSamplesLoading = loading,
    samplesLoadFailed = failed
)

private const val MAX_DEARROW_VIDEOS = 30
private const val MAX_IMPORT_FILE_BYTES = 8L * 1024 * 1024
private const val DEARROW_CONCURRENCY = 4

internal fun shouldDispatchPlaybackStartSideEffects(startPaused: Boolean): Boolean = !startPaused

internal fun shouldContinueMotionPrefetch(
    activeKey: String,
    currentKey: String,
    nextKey: String,
    queueChanged: Boolean
): Boolean = when (activeKey) {
    nextKey -> true
    currentKey -> !queueChanged
    else -> false
}

internal fun shouldRefreshMotionArtworkOwnership(
    previous: DerbisInterfaceSettings,
    next: DerbisInterfaceSettings
): Boolean = previous.motionArtworkWifiOnly != next.motionArtworkWifiOnly ||
    previous.dataSaverEnabled != next.dataSaverEnabled

internal fun resumeStartPositionMs(pendingSeekMs: Long, durationMs: Long): Long =
    pendingSeekMs.takeIf { positionMs ->
        positionMs > 1500L && (durationMs <= 0L || positionMs < durationMs)
    } ?: 0L

/** A tap on a track is a fresh selection, distinct from resuming the player after a pause or restore. */
internal fun explicitTrackStartPositionMs(): Long = 0L

/** Data Saver never blocks a listener's explicit action; it only removes background network work. */
internal fun dataSaverBlocksBackgroundNetwork(settings: DerbisInterfaceSettings): Boolean = settings.dataSaverEnabled

internal fun shouldReuseFreshCurrentsRequest(
    activeRequestLanguage: String,
    requestedLanguage: String,
    force: Boolean
): Boolean = !force && activeRequestLanguage == requestedLanguage


internal fun selectYoutubeShortSample(list: List<Track>, requested: Track): Track? {
    if (list.isEmpty()) return null
    val selected = list.firstOrNull { candidate -> sameYoutubeShortSample(candidate, requested) }
        ?: requested
    return selected.takeIf(::isYoutubeShortTrack)
}

internal fun sameYoutubeShortSample(left: Track, right: Track): Boolean {
    val videoId = PlaybackSourceIdentity.sourceVideoId(left)
    return videoId.isNotBlank() && videoId == PlaybackSourceIdentity.sourceVideoId(right)
}


internal fun monotonicDownloadProgress(current: Int?, incoming: Int): Int {
    val safeIncoming = incoming.coerceIn(1, 99)
    val safeCurrent = current?.coerceIn(1, 99) ?: 1
    return maxOf(safeCurrent, safeIncoming)
}

private val PLAYBACK_TITLE_PRODUCTION_MARKER = Regex(
    """[(\[][^)\]]*\b(official|ufficiale|oficial|lyric|lyrics|testo|audio|video|visualizer|visualiser|clip)\b[^)\]]*[)\]]""",
    RegexOption.IGNORE_CASE
)
private val PLAYBACK_TITLE_FEATURE_GROUP = Regex(
    """[(\[]\s*(feat|ft|featuring|con|with)\b\.?[^)\]]*[)\]]""",
    RegexOption.IGNORE_CASE
)
private val PLAYBACK_TITLE_FEATURE_TAIL = Regex(
    """\s(feat|ft|featuring)\b\.?\s.*$""",
    RegexOption.IGNORE_CASE
)
private val PLAYBACK_TITLE_TRAILING_MARKER = Regex(
    """\s[-–|]\s(official\s+)?(music\s+)?(video|audio|lyrics?\s+video)\s*$""",
    RegexOption.IGNORE_CASE
)

internal fun playbackTitleKey(title: String): String {
    val core = title
        .replace(PLAYBACK_TITLE_PRODUCTION_MARKER, " ")
        .replace(PLAYBACK_TITLE_FEATURE_GROUP, " ")
        .replace(PLAYBACK_TITLE_FEATURE_TAIL, " ")
        .replace(PLAYBACK_TITLE_TRAILING_MARKER, " ")
    return playbackTextKey(core).ifBlank { playbackTextKey(title) }
}

internal fun isPlaybackCandidateCompatible(target: Track, candidate: Track): Boolean {
    when (recordingIdentityMatch(target.isrc, candidate.isrc)) {
        RecordingIdentityMatch.Exact -> return true
        RecordingIdentityMatch.Conflict -> return false
        RecordingIdentityMatch.Unknown -> Unit
    }
    val targetTitle = playbackTitleKey(target.title)
    val candidateTitle = playbackTitleKey(candidate.title)
    if (targetTitle.isBlank() || candidateTitle.isBlank()) return false

    val targetTitleTokens = playbackTokens(targetTitle)
    val candidateTitleTokens = playbackTokens(candidateTitle).toSet()
    val titleMatches = targetTitleTokens.count { it in candidateTitleTokens }
    val titleCoverage = if (targetTitleTokens.isEmpty()) 0.0 else titleMatches.toDouble() / targetTitleTokens.size.toDouble()
    val titleCompatible = candidateTitle == targetTitle ||
        candidateTitle.startsWith("$targetTitle ") ||
        targetTitle.startsWith("$candidateTitle ") ||
        titleCoverage >= 0.8
    if (!titleCompatible) return false

    val targetArtistTokens = playbackArtistTokens(target.artist)
    if (targetArtistTokens.isEmpty()) return true
    if (target.artistBrowseIds.isNotEmpty() && candidate.artistBrowseIds.any { it in target.artistBrowseIds }) {
        return true
    }
    val candidateArtistTokens = playbackArtistTokens("${candidate.artist} ${candidate.title}").toSet()
    val artistMatches = targetArtistTokens.count { it in candidateArtistTokens }
    val requiredMatches = maxOf(1, (targetArtistTokens.size + 1) / 2)
    return artistMatches >= requiredMatches
}

internal fun playbackCandidateScore(
    target: Track,
    candidate: Track,
    rewardDurationMatch: Boolean = true
): Int {
    when (recordingIdentityMatch(target.isrc, candidate.isrc)) {
        RecordingIdentityMatch.Exact -> return 10_000
        RecordingIdentityMatch.Conflict -> return Int.MIN_VALUE
        RecordingIdentityMatch.Unknown -> Unit
    }
    val targetTitle = playbackTextKey(target.title)
    val targetArtist = playbackTextKey(target.artist)
    val candidateTitle = playbackTextKey(candidate.title)
    val candidateArtist = playbackTextKey(candidate.artist)
    val candidateBlob = playbackTextKey("${candidate.title} ${candidate.artist} ${candidate.album}")
    val titleTokens = playbackTokens(targetTitle)
    val artistTokens = playbackArtistTokens(target.artist)
    var score = 0
    when {
        candidateTitle == targetTitle -> score += 140
        candidateTitle.contains(targetTitle) || targetTitle.contains(candidateTitle) -> score += 95
        titleTokens.isNotEmpty() && titleTokens.all { candidateBlob.split(' ').contains(it) } -> score += 70
    }
    when {
        targetArtist.isNotBlank() && candidateArtist == targetArtist -> score += 80
        targetArtist.isNotBlank() && (candidateArtist.contains(targetArtist) || targetArtist.contains(candidateArtist)) -> score += 55
        artistTokens.isNotEmpty() && artistTokens.all { candidateBlob.split(' ').contains(it) } -> score += 35
    }
    val penaltyTerms = listOf("karaoke", "cover", "reaction", "sped up", "slowed", "instrumental", "remix", "live", "nightcore")
    if (penaltyTerms.any { candidateBlob.contains(it) } && penaltyTerms.none { targetTitle.contains(it) }) score -= 60
    if (candidate.source.contains("YouTube Music", ignoreCase = true)) score += 18
    if (candidate.source.contains("Extractor", ignoreCase = true)) score += 8
    if (candidate.durationMs > 0L && target.durationMs > 0L) {
        val delta = kotlin.math.abs(candidate.durationMs - target.durationMs)
        if (delta <= 5_000L) {
            if (rewardDurationMatch) score += 30
        } else if (delta > 35_000L) {
            score -= 25
        }
    }
    return score
}

private val PLAYBACK_AUDIO_ONLY_MARKER = Regex(
    """[(\[]\s*(official\s+|full\s+)?(audio|lyrics?\s+video|lyrics?|testo|visualizer|visualiser)\s*[)\]]""" +
        """|\bofficial\s+audio\b|\baudio\s+ufficiale\b""",
    RegexOption.IGNORE_CASE
)

internal const val VIDEO_AUDIO_ONLY_PENALTY = 10_000

private val PLAYBACK_FAN_UPLOAD_MARKER = Regex(
    """\b(karaoke|legendad[oa]|tradu[cç][aã]o|traducida|traduzione|subtitulad[oa]|sub\s+espa[nñ]ol|letra|lyrics?|cover|reaction)\b""",
    RegexOption.IGNORE_CASE
)

internal fun videoPlaybackCandidateScore(target: Track, candidate: Track): Int {
    val recordingScore = playbackCandidateScore(target, candidate, rewardDurationMatch = false)
    if (recordingScore == Int.MIN_VALUE) return Int.MIN_VALUE
    val type = candidate.videoType
    val videoPreference = when {
        YoutubeMusicVideoType.isOfficialVideo(type) -> 20_000
        YoutubeMusicVideoType.isArtTrack(type) -> -20_000
        YoutubeMusicVideoType.isVideo(type) -> 1_000
        else -> 0
    }
    val officialChannel = target.artistBrowseIds.isNotEmpty() &&
        candidate.artistBrowseIds.any { it in target.artistBrowseIds }
    val audioOnlyUpload = PLAYBACK_AUDIO_ONLY_MARKER.containsMatchIn(candidate.title)
    val fanUpload = PLAYBACK_FAN_UPLOAD_MARKER.containsMatchIn(candidate.title) &&
        !PLAYBACK_FAN_UPLOAD_MARKER.containsMatchIn(target.title)
    return recordingScore + videoPreference +
        (if (officialChannel) 6_000 else 0) -
        (if (audioOnlyUpload) VIDEO_AUDIO_ONLY_PENALTY else 0) -
        (if (fanUpload) VIDEO_AUDIO_ONLY_PENALTY else 0) +
        videoViewCountBonus(candidate.youtubeViewCount)
}

internal fun Track.forModeResolution(): Track =
    copy(streamUrl = "", videoStreamUrl = "", playbackManifest = null)

internal fun Track.withPreservedAudioIdentity(source: Track): Track {
    if (audioVideoId.isNotBlank()) return this
    val audioId = source.audioVideoId.trim().ifBlank {
        youtubePlayableTrack(source)?.audioVideoId?.trim().orEmpty()
    }
    return if (audioId.isBlank()) this else copy(audioVideoId = audioId)
}

internal fun videoCandidateId(candidate: Track): String =
    youtubeVideoId(candidate.videoUrl).ifBlank { candidate.id.trim() }

internal const val VIDEO_PAIRING_AUTHORITY_BONUS = 20_000

internal const val VIDEO_PROVIDER_RANK_STEP = 200

internal fun selectPreferredVideoPlaybackCandidate(
    target: Track,
    candidates: List<Track>,
    authoritativeIds: Set<String> = emptySet()
): Track? {
    val videoPrimary = YoutubeMusicVideoType.isVideo(target.videoType)
    val audioIdentityIds = buildSet {
        add(target.audioVideoId.trim())
        if (!videoPrimary) {
            add(target.id.trim())
            add(youtubeVideoId(target.videoUrl).trim())
        }
    }.filter { YOUTUBE_PLAYABLE_VIDEO_ID.matches(it) }.toSet() - target.counterpartVideoId.trim()
    return candidates.asSequence()
        .mapIndexed { rank, candidate -> rank to candidate }
        .filter { (_, candidate) ->
            val candidateId = videoCandidateId(candidate)
            YOUTUBE_PLAYABLE_VIDEO_ID.matches(candidateId) &&
                candidateId !in audioIdentityIds &&
                !YoutubeMusicVideoType.isArtTrack(candidate.videoType)
        }
        .filter { (_, candidate) -> isPlaybackCandidateCompatible(target, candidate) }
        .maxByOrNull { (rank, candidate) ->
            val candidateId = videoCandidateId(candidate)
            val authority = if (
                candidateId in authoritativeIds && YoutubeMusicVideoType.isVideo(candidate.videoType)
            ) {
                VIDEO_PAIRING_AUTHORITY_BONUS
            } else {
                0
            }
            videoPlaybackCandidateScore(target, candidate) + authority - rank * VIDEO_PROVIDER_RANK_STEP
        }
        ?.second
}

private val PLAYBACK_TEXT_BRACKETS = Regex("""[()\[\]]""")
private val PLAYBACK_TEXT_NON_WORD = Regex("""[^a-z0-9àèéìòóùçñäöüß\s]""")
private val PLAYBACK_TEXT_WHITESPACE = Regex("""\s+""")

internal fun playbackTextKey(value: String): String {
    return value.lowercase()
        .replace(PLAYBACK_TEXT_BRACKETS, " ")
        .replace(PLAYBACK_TEXT_NON_WORD, " ")
        .replace(PLAYBACK_TEXT_WHITESPACE, " ")
        .trim()
}

private fun playbackTokens(value: String): List<String> {
    return playbackTextKey(value).split(' ').filter { it.length >= 2 }
}

private fun playbackArtistTokens(value: String): List<String> {
    val ignored = setOf("feat", "featuring", "ft", "and", "the", "con", "with", "vs")
    return playbackTokens(value).filterNot { it in ignored }
}

internal fun selectArtistMotionSeed(
    profileName: String,
    tracks: List<Track>,
    isLocal: (Track) -> Boolean
): Track? = selectArtistMotionSeeds(profileName, tracks, isLocal).firstOrNull()

internal fun selectArtistMotionSeeds(
    profileName: String,
    tracks: List<Track>,
    isLocal: (Track) -> Boolean,
    limit: Int = MAX_ARTIST_MOTION_SEEDS
): List<Track> = tracks.filter { candidate ->
    !isLocal(candidate) &&
        primaryMotionArtistMatches(
            MotionTrackIdentity.from(candidate).artists,
            listOf(profileName)
        )
}.take(limit)

private const val MAX_ARTIST_MOTION_SEEDS = 4

internal suspend fun firstAvailableMotionArtwork(
    attempts: List<suspend () -> MotionArtwork?>
): MotionArtwork? = channelFlow {
    attempts.forEach { attempt -> launch { send(attempt()) } }
}.firstOrNull { it != null }

internal fun selectAlbumMotionSeed(
    detail: AlbumDetail,
    isLocal: (Track) -> Boolean
): Track? = detail.tracks.firstOrNull { candidate ->
    !isLocal(candidate) && albumMotionSeedMatches(
        track = candidate,
        albumTitle = detail.album.title,
        albumArtist = detail.album.artist
    )
}

internal fun albumMotionSeedMatches(track: Track, albumTitle: String, albumArtist: String): Boolean {
    val identity = MotionTrackIdentity.from(track)
    if (albumArtist.isNotBlank() && !primaryMotionArtistMatches(identity.artists, listOf(albumArtist))) return false
    if (albumTitle.isBlank() || identity.album.isBlank()) return true
    return normalizeMotionText(identity.album) == normalizeMotionText(albumTitle)
}

internal fun canPublishAlbumMotionArtwork(
    visible: AlbumDetail?,
    expected: AlbumDetail,
    albumVisible: Boolean,
    animationsEnabled: Boolean,
    motionArtworkEnabled: Boolean
): Boolean {
    if (!albumVisible || !animationsEnabled || !motionArtworkEnabled || visible == null) return false
    val expectedBrowseId = expected.album.browseId
    if (expectedBrowseId.isNotBlank() && visible.album.browseId.isNotBlank()) {
        return visible.album.browseId.equals(expectedBrowseId, ignoreCase = true)
    }
    return visible.album.title.equals(expected.album.title, ignoreCase = true) &&
        visible.album.artist.equals(expected.album.artist, ignoreCase = true)
}

class DerbisViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = YoutubeMusicRepository(application.applicationContext)
    private val shortsRepository = YoutubeShortsRepository(application.applicationContext)
    private val shortsCache = YoutubeShortsCache(application.applicationContext)
    private val artistRepository = ArtistRepository(repository, application.applicationContext)
    private val chartsRepository = ChartsRepository(application.applicationContext)
    private val editorialChartsRepository = EditorialChartsRepository.get(application.applicationContext)
    private val officialArtworkRepository = OfficialArtworkRepository(application.applicationContext)
    private val trackCreditsRepository by lazy { TrackCreditsRepository.get(application.applicationContext) }
    private val motionArtworkEngine = MotionArtworkEngine(application.applicationContext)
    private val database = DerbisDatabase.get(application.applicationContext)
    private val downloadedTracksDao = database.downloadedTracksDao()
    private val offlineDownloadTasksDao = database.offlineDownloadTasksDao()
    private val downloadedMediaSizeCache = ConcurrentHashMap<String, Long>()
    private val appUpdateRepository = AppUpdateRepository(application.applicationContext)
    private val lyricsRepository = LyricsRepository(application.applicationContext)
    private val sponsorBlockRepository = SponsorBlockRepository()
    private val resolver = PlaybackResolver.getInstance(application.applicationContext)
    private val subsonicSettings = SubsonicSettingsStore(application)
    private val subsonicClient = SubsonicClient()

    /**
     * What the settings row shows about the home server.
     *
     * Deliberately not part of DerbisUiState: it is read by one screen, it changes only when the
     * listener edits the form, and folding it into the main state would mean every screen
     * recomposes when a server address changes.
     */
    private val _subsonicSummary = MutableStateFlow(SubsonicServerSummary())
    val subsonicSummary: StateFlow<SubsonicServerSummary> = _subsonicSummary.asStateFlow()

    private val _subsonicTest = MutableStateFlow<SubsonicTestState>(SubsonicTestState.Idle)
    val subsonicTest: StateFlow<SubsonicTestState> = _subsonicTest.asStateFlow()

    private val providerRouter = DerbisProviderRouter(
        catalogProviders = listOf(
            YoutubeMusicCatalogProvider(repository),
            MemoryCatalogProvider(repository),
            SubsonicCatalogProvider(subsonicSettings, subsonicClient)
        ),
        playbackProviders = listOf(
            CachedPlaybackProvider(resolver),
            DerbisNativePlaybackProvider(resolver),
            SubsonicPlaybackProvider(subsonicSettings, subsonicClient)
        )
    )
    private val playlistImporter by lazy {
        com.yasuda.derbis.data.UniversalPlaylistImporter(
            context = getApplication<Application>().applicationContext,
            playlistStore = playlistStore,
            youtubeRepository = repository
        )
    }
    private val playlistImportCatalog by lazy {
        val metadata = com.yasuda.derbis.data.playlistimport.PlaylistImportMetadata(
            com.yasuda.derbis.data.apple.AppleMetadataEnricher(getApplication<Application>()),
            { query -> spotifySearchClient.search(query, 12).songs },
            { ChartsCatalog.defaultRegionForLanguage(_state.value.languageCode).country }
        )
        com.yasuda.derbis.data.playlistimport.PlaylistImportCatalog(
            repository = repository,
            localTracks = { localLibrary.availableMedia.first().map { it.toLocalTrack() } },
            languageCode = { _state.value.languageCode },
            metadataSearch = metadata::search,
            youtubeSearch = { query -> repository.searchYoutubeForImport(query, 12) },
            albumSource = object : com.yasuda.derbis.data.playlistimport.ImportAlbumSource {
                override suspend fun albums(query: String, languageCode: String) =
                    repository.searchAlbumsForImport(query, languageCode)

                override suspend fun tracks(album: com.yasuda.derbis.domain.AlbumHit, languageCode: String) =
                    repository.albumTracksForImport(album, languageCode)
            },
            durationLookup = { videoId, languageCode -> repository.videoDurationForImport(videoId, languageCode) }
        )
    }
    val playlistImport: PlaylistImportController by lazy {
        val appContext = getApplication<Application>().applicationContext
        val fetcher = com.yasuda.derbis.data.playlistimport.PlaylistImportFetcher(
            com.yasuda.derbis.data.network.DerbisHttpClientFactory.media(appContext)
        )
        PlaylistImportController(
            scope = viewModelScope,
            adapters = listOf(
                com.yasuda.derbis.data.playlistimport.DerbisSharePlaylistAdapter(),
                com.yasuda.derbis.data.playlistimport.TextPlaylistAdapter(),
                com.yasuda.derbis.data.playlistimport.YoutubePlaylistAdapter(repository) { _state.value.languageCode },
                com.yasuda.derbis.data.playlistimport.SpotifyPlaylistAdapter(fetcher),
                com.yasuda.derbis.data.playlistimport.DeezerPlaylistAdapter(fetcher),
                com.yasuda.derbis.data.playlistimport.AppleMusicPlaylistAdapter(fetcher),
                com.yasuda.derbis.data.playlistimport.JioSaavnPlaylistAdapter(fetcher),
                com.yasuda.derbis.data.playlistimport.BandcampAlbumAdapter(fetcher)
            ),
            catalog = playlistImportCatalog,
            store = com.yasuda.derbis.data.playlistimport.PlaylistImportSessionStore(
                java.io.File(appContext.filesDir, "playlist-import-sessions")
            ),
            gateway = object : PlaylistImportGateway {
                override fun languageCode(): String = _state.value.languageCode

                override suspend fun commit(name: String, tracks: List<Track>, playlistId: String) =
                    playlistStore.createWithTracks(name, tracks, playlistId)

                override suspend fun append(playlistId: String, tracks: List<Track>) =
                    playlistStore.addTracks(playlistId, tracks)

                override fun playlistsChanged() = loadPlaylists()

                override fun openPlaylist(playlistId: String) = this@DerbisViewModel.openPlaylist(playlistId)
            }
        )
    }
    private val deArrowRepository = lazy { DeArrowRepository(DeArrowApi()) }
    private val videoMetadataEnhancer by lazy { VideoMetadataEnhancer(deArrowRepository.value) }
    private val derbisContext: Context get() = getApplication<Application>().applicationContext
    private val recognitionController: MusicRecognitionController
        get() = DerbisRecognitionCenter.get(derbisContext)
    private val recognitionCatalogMatcher by lazy { RecognitionCatalogMatcher(repository) }
    private val networkStore by lazy { DerbisNetworkStore(derbisContext) }
    private val autoEqCatalogDelegate = lazy {
        AutoEqCatalogController(viewModelScope, AutoEqCatalogRepository(derbisContext))
    }
    private val autoEqCatalogController by autoEqCatalogDelegate
    val autoEqCatalog: StateFlow<AutoEqCatalogUiState> get() = autoEqCatalogController.state
    private val jamBridge = object : JamPlayerBridge {
        override fun snapshot(): JamPlaybackSnapshot = jamPlaybackSnapshot()

        override suspend fun applyRemoteState(state: JamSessionState) = applyJamRemoteState(state)

        override suspend fun applyAction(action: JamAction) = applyJamAction(action)
    }
    private val jamControllerDelegate = lazy { JamController(viewModelScope, jamBridge) }
    private val jamController by jamControllerDelegate
    private val sharedMediaResolver = SharedMediaResolver(
        providerRouter = providerRouter,
        sharedPlaylistTracks = { playlist, languageCode ->
            playlistImporter.resolveSharedPlaylistTracks(playlist, languageCode)
        }
    )
    private val returnYoutubeDislikeRepository = ReturnYoutubeDislikeRepository()
    private val youtubeCommentsRepository = YoutubeCommentsRepository()
    private val moodEngine = MoodEngine()
    private val lyricsEngine = LyricsEngine()
    private val localIntelligence = DerbisLocalIntelligence()
    private val backupManager = DerbisBackupManager(application.applicationContext)
    private val player = DerbisPlayer(application.applicationContext)
    private val playbackWarmup = PlaybackWarmup(application.applicationContext)
    private val adaptivePlaybackPolicy = AdaptivePlaybackPolicy(application.applicationContext)
    // Rule 9 — system reduce motion. Reads Settings.Global's animator duration scale; when the
    // user turns system animations off, in-app animation is suppressed too. Computed with the
    // stored preference rather than replacing it (the stored value is the user's choice).
    private fun effectiveAnimationsEnabled(stored: Boolean): Boolean =
        stored &&
            !com.yasuda.derbis.ui.theme.systemAnimationsDisabled(getApplication<android.app.Application>().applicationContext.contentResolver) &&
            !adaptivePlaybackPolicy.current(videoMode = false).lowRam
    private val queueEngine = PersistentQueueEngine.get(application.applicationContext)
    private val localLibrary = LocalLibraryRepository.get(application.applicationContext)
    private val offlineExporter = OfflineAudioExporter(application.applicationContext, resolver)
    private val favoritesStore = FavoritesStore(application.applicationContext)
    private val favoriteMutationMutex = Mutex()
    private val smartOfflineSettingsMutationMutex = Mutex()
    private var pendingLyricsStudioWrites = 0
    private var lyricsStudioMutationGeneration = 0L
    private var pendingHomeStudioWrites = 0
    private var homeStudioMutationGeneration = 0L
    private var pendingMiniPlayerStudioWrites = 0
    private var miniPlayerStudioMutationGeneration = 0L
    private var pendingNavigationStudioWrites = 0
    private var navigationStudioMutationGeneration = 0L
    private var pendingTabBarConfigWrites = 0
    private var tabBarConfigMutationGeneration = 0L
    private val smartOfflineSettingsMutationId = AtomicLong()
    @Volatile private var pendingSmartOfflineSettings: DerbisSmartOfflineSettings? = null
    private val recommendationFeedbackMutationMutex = Mutex()
    private val followedArtistsStore = FollowedArtistsStore(application.applicationContext)
    private val speedDialStore = SpeedDialStore(application.applicationContext)
    private val speedDialLoaded = CompletableDeferred<Unit>()
    private val excludedArtistsStore = com.yasuda.derbis.data.ExcludedArtistsStore(application.applicationContext)
    private val recommendationFeedbackStore =
        com.yasuda.derbis.data.RecommendationFeedbackStore(application.applicationContext)
    private val playlistStore = com.yasuda.derbis.data.PlaylistStore(application.applicationContext)
    private val mixStudioStore = com.yasuda.derbis.data.DerbisMixStudioStore(application.applicationContext)
    val mixStudio = DerbisMixStudioController(
        scope = viewModelScope,
        savePlan = { plan -> mixStudioStore.save(plan) }
    )
    val personalCollections = PersonalCollectionsController(application.applicationContext, viewModelScope)
    val playlistStudio = PlaylistStudioController(
        scope = viewModelScope,
        gateway = PlaylistStudioStoreGateway(application.applicationContext, playlistStore) { playlistId ->
            loadPlaylists()
            viewModelScope.launch { refreshOpenPlaylist(playlistId) }
        }
    )
    val mixLab = MixLabController(
        scope = viewModelScope,
        gateway = object : MixLabGateway {
            override suspend fun candidatePool(): List<MixLabCandidate> {
                val current = _state.value
                return MixLabCandidateSource.assemble(
                    favorites = current.favorites,
                    homeSections = current.homeSections,
                    charts = current.charts,
                    followedArtistsStore = followedArtistsStore,
                    listeningPulseStore = listeningPulseStore
                )
            }

            override suspend fun exclusions(): ArtistExclusions = _state.value.artistExclusions

            override suspend fun canonicalSources(): List<Track> = _state.value.favorites + _state.value.charts

            override suspend fun saveAsPlaylist(name: String, tracks: List<Track>): String {
                val playlist = playlistStore.createForStudio(name, tracks)
                createPlaylistTag(MIX_LAB_PLAYLIST_TAG, assignToPlaylistId = playlist.id)
                return playlist.id
            }

            override fun onSaved(playlistId: String) {
                loadPlaylists()
                viewModelScope.launch { refreshOpenPlaylist(playlistId) }
            }
        }
    )
    private val preferences = DerbisPreferences(application.applicationContext)
    private val profilePhotoStore = ProfilePhotoStore(application.applicationContext)
    private val audioSettingsPersistence = AudioSettingsPersistenceCoordinator(preferences::setAudioSettings)
    private val homeSnapshotCache = DerbisHomeSnapshotCache(application.applicationContext)
    private val smartMusicProfileStore = DerbisSmartMusicProfileStore(application.applicationContext)
    private val smartOrbitStore = SmartOrbitStore(application.applicationContext)
    private val listeningPulseStore = ListeningPulseStore(application.applicationContext)
    private val externalCredentialStore = com.yasuda.derbis.data.security.AndroidKeystoreCredentialStore(application.applicationContext)
    private val lastFmScrobbling = com.yasuda.derbis.feature.scrobbling.LastFmScrobbleProvider(externalCredentialStore)
    private val listenBrainzScrobbling = com.yasuda.derbis.feature.scrobbling.ListenBrainzScrobbleProvider(externalCredentialStore)
    private val youtubeMusicHistory = com.yasuda.derbis.data.youtubemusic.YoutubeMusicHistoryProvider(
        application.applicationContext,
        videoId = { track -> youtubePlayableTrack(track)?.videoUrl?.let(::youtubeVideoId) }
    )
    private val scrobbling = com.yasuda.derbis.feature.scrobbling.ScrobblingCoordinator(
        listOf(lastFmScrobbling, listenBrainzScrobbling, youtubeMusicHistory)
    )
    private val listeningPulseEngine = ListeningPulseEngine()
    private val listeningRecapRepository = ListeningRecapRepository(listeningPulseStore)
    private val startupSmartProfile = smartMusicProfileStore.load()
    private val startupSettings = preferences.snapshot()
    private val startupExploreDiscovery = preferences.loadExploreDiscovery(startupSettings.languageCode)
    private val startupContentCountry = preferences.contentCountry().also { country ->
        if (country.length == 2) {
            com.yasuda.derbis.domain.DerbisContentLocales.setPreferredCountry(country)
        }
    }
    private val startupChartRegion = ChartsCatalog.startupRegion(
        storedRegionId = preferences.chartRegionId().ifBlank { startupContentCountry.lowercase(Locale.ROOT) },
        deviceCountry = startupContentCountry.ifBlank { Locale.getDefault().country },
        languageCode = startupSettings.languageCode
    )
    private val vaultRuntimeState = preferences.vaultRuntimeState()
    private val startupMoods = moodEngine.moodsForLanguage(startupSettings.languageCode)
    private val _integrationAuthorizationUrls = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val integrationAuthorizationUrls = _integrationAuthorizationUrls.asSharedFlow()
    // Restored before the first frame: if the process died under Liquid Glass (or anywhere
    // else), the user comes back to the tab they were on instead of the default tab. Player
    // itself is not a cold-start destination, so it resolves to whatever tab was behind it.
    private val restoredTab = DerbisTab.entries.firstOrNull { it.name == preferences.lastKnownTab() }
        ?.takeIf { it != DerbisTab.Player }
        ?: DerbisTab.Home
    private val _state = MutableStateFlow(
        DerbisUiState(
            selectedTab = restoredTab,
            moods = startupMoods,
            tastes = moodEngine.tastesForLanguage(startupSettings.languageCode),
            quickPickSeeds = DerbisStartupCatalog.quickPickSeeds(startupSettings.languageCode),
            chartRegions = ChartsCatalog.regions,
            selectedChartId = startupChartRegion.id,
            selectedMood = startupMoods.firstOrNull(),
            isSearching = false,
            embeddedMetadataWriterReady = offlineExporter.embeddedMetadataWriterReady,
            smartProfile = startupSmartProfile,
            audioNormalization = startupSettings.audioNormalization,
            audioSettings = startupSettings.audioSettings,
            lyricsTranslationEnabled = startupSettings.lyricsTranslationEnabled,
            lyricsStudioSettings = startupSettings.lyricsStudioSettings,
            homeStudioSettings = startupSettings.homeStudioSettings,
            interfaceSettings = startupSettings.interfaceSettings,
            downloadSettings = startupSettings.downloadSettings,
            smartOfflineSettings = startupSettings.smartOfflineSettings,
            backupSettings = startupSettings.backupSettings,
            automationSettings = startupSettings.automationSettings,
            lastBackupAtMs = vaultRuntimeState.first,
            backupLocationUri = vaultRuntimeState.second.takeIf { it.isNotBlank() },
            playbackDiagnostics = resolver.playbackDiagnostics(),
            recognitionAvailable = DerbisRecognitionCenter.isAvailable,
            exploreCategories = startupExploreDiscovery?.categories.orEmpty(),
            exploreCategoryArtwork = startupExploreDiscovery?.artwork.orEmpty()
        )
    )
    private val spotifySearchClient by lazy {
        com.yasuda.derbis.data.spotify.SpotifySearchClient(
            catalogSearch = editorialChartsRepository::searchSpotifyMetadata,
            countryProvider = { ChartsCatalog.defaultRegionForLanguage(_state.value.languageCode).country }
        )
    }
    private val searchEngine = DerbisSearchEngine(
        scope = viewModelScope,
        backend = YoutubeMusicSearchBackend(
            repository = repository,
            artistRepository = artistRepository,
            providerRouter = providerRouter,
            spotifyClient = spotifySearchClient,
            localCandidateSource = ::localSearchCandidates,
            playableTrack = { track -> youtubePlayableTrack(track) != null }
        ),
        sideEffects = object : SearchSideEffects {
            override fun onRemoteTracks(tracks: List<Track>) = applyRemoteSearchTracks(tracks)

            override fun onPrefetch(tracks: List<Track>) = prefetchSearchResults(tracks)

            override fun onLatency(report: SearchLatencyReport) {
                if (BuildConfig.DEBUG) Timber.tag(SEARCH_LATENCY_LOG_TAG).d(report.format())
            }
        }
    )
    private var replacementSearchJob: Job? = null
    private val automationMutationMutex = kotlinx.coroutines.sync.Mutex()
    private var sharedMediaJob: Job? = null
    private var recognitionCollectorJob: Job? = null
    private var recognitionHistoryJob: Job? = null
    private var favoriteStoreJob: Job? = null
    private var recognitionMatchJob: Job? = null
    private var jamStateJob: Job? = null
    private var networkTestJob: Job? = null
    private var videoMetadataJob: Job? = null
    private var playJob: Job? = null
    private var modeSwitchJob: Job? = null
    private var audioModeOrigin: Track? = null
    private var streamRecoveryJob: Job? = null
    private var alternateModePrefetchJob: Job? = null
    private val verifiedVideoIdentityCache = Collections.synchronizedMap(
        object : LinkedHashMap<String, Track>(VERIFIED_VIDEO_IDENTITY_CACHE_SIZE, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Track>?): Boolean {
                return size > VERIFIED_VIDEO_IDENTITY_CACHE_SIZE
            }
        }
    )
    private var youtubeEngagementJob: Job? = null
    private var youtubeDislikeJob: Job? = null
    private var youtubeCommentsJob: Job? = null
    private var youtubeCommentsPageJob: Job? = null
    private val youtubeCommentReplyJobs = ConcurrentHashMap<String, Job>()
    private val youtubeCommentContinuationHistory = linkedSetOf<String>()
    private var lastLiveChatPageAtMs = 0L
    private val youtubeEngagementGeneration = AtomicLong(0L)
    private var prefetchJob: Job? = null
    private var advancedPrefetchJob: Job? = null
    private var advancedPrefetchKey: AdvancedPrefetchKey? = null
    private var chartEnrichJob: Job? = null
    private var chartArtworkJob: Job? = null
    private var orbitArtworkJob: Job? = null
    private var motionArtworkJob: Job? = null
    @Volatile private var motionArtworkRequestKey: String? = null
    @Volatile private var motionArtworkRequestGeneration: Long = 0L
    private val motionArtworkRequestToken = AtomicLong(0L)
    private var motionArtworkSessionRetryKey: String? = null
    private var motionArtworkSessionRetryAttempts: Int = 0
    private var motionArtworkPrefetchJob: Job? = null
    @Volatile private var motionArtworkPrefetchKey: String? = null
    @Volatile private var motionArtworkPrefetchToken = 0L
    private var sleepTimerCollectorJob: Job? = null
    private var audioSettingsPersistJob: Job? = null
    private var similarSongsSeedJob: Job? = null
    private var jamSimilarSongJob: Job? = null
    private var similarSongsJob: Job? = null
    private var similarSongsSeedIdentity: String = ""
    private val similarSongsGeneration = AtomicLong(0L)
    private var lyricsJob: Job? = null
    private var lyricsVersionsJob: Job? = null
    private var lyricsPrefetchJob: Job? = null
    private var lyricsTrackId: String = ""
    private var lyricsRequestGeneration = 0L
    private var lyricsVersionsGeneration = 0L
    private var sponsorJob: Job? = null
    private var listPrefetchJob: Job? = null
    private var updateJob: Job? = null
    private var artistJob: Job? = null
    @Volatile private var artistPlaceholder: ArtistProfile? = null
    private var artistLoreJob: Job? = null
    private var albumJob: Job? = null
    private var playlistHitJob: Job? = null
    private var albumFavoriteJob: Job? = null
    private var artistMotionJob: Job? = null
    private var artistMotionRequest: ArtistMotionRequest? = null
    private var artistMotionPublished = false
    private var albumMotionJob: Job? = null
    private var homeFeedJob: Job? = null
    private var homeAlbumsJob: Job? = null
    private var homeArtistsJob: Job? = null
    private var chartsJob: Job? = null
    private var chartPrefetchJob: Job? = null
    private var chartMemoryWarmJob: Job? = null
    private var chartCatalogPrimeJob: Job? = null
    private var homeSnapshotJob: Job? = null
    private var homeResonanceJob: Job? = null
    private var homeArtistsFingerprint: String = ""
    private val deferredHomeArtistsSnapshot = AtomicReference<List<ArtistHit>?>(null)
    private var radarJob: Job? = null
    private var releaseNotificationSettingsJob: Job? = null
    private var followedArtistsJob: Job? = null
    private var forgottenFavoritesJob: Job? = null
    private var excludedArtistsGeneration = 0L
    private var followedArtistsGeneration = 0L
    private var radioJob: Job? = null
    private val radioSession = AtomicReference<RadioSession?>(null)
    private var sponsorSegments: List<SponsorSegment> = emptyList()
    private val sponsorSkipTracker = SponsorBlockSkipOnceTracker()
    private val tabBackStack = ArrayDeque<DerbisTab>()

    private sealed interface DetailPage {
        data class AlbumPage(val detail: AlbumDetail) : DetailPage
        data class ArtistPage(val profile: ArtistProfile, val listStateKey: String) : DetailPage
    }

    private val detailBackStack = ArrayDeque<DetailPage>()

    private class DetailFlags(
        val showAlbum: Boolean,
        val showArtist: Boolean,
        val albumLoading: Boolean,
        val artistLoading: Boolean
    )

    private class PlayerReturnDetail(
        val flags: DetailFlags,
        val openPlaylistId: String?,
        val playlistHitPreview: PlaylistHitPreview?,
        val detailReturnTarget: DetailReturnTarget,
        val backStack: List<DetailPage>
    )

    private var playerReturnDetail: PlayerReturnDetail? = null

    private fun pushDetailPage(page: DetailPage) {
        detailBackStack.addLast(page)
        while (detailBackStack.size > 12) {
            detailBackStack.removeFirst()
        }
    }

    private fun nextArtistListStateKey(browseId: String): String {
        val stableBrowseId = browseId.trim()
        return if (stableBrowseId.isNotBlank()) {
            "browse:$stableBrowseId"
        } else {
            "fallback:${artistListStateGeneration.incrementAndGet()}"
        }
    }

    private fun restoreDetailPage(): Boolean {
        val page = detailBackStack.removeLastOrNull() ?: return false
        when (page) {
            is DetailPage.AlbumPage -> {
                _state.update {
                    it.copy(
                        showAlbum = true,
                        albumLoading = false,
                        albumError = null,
                        albumDetail = page.detail,
                        albumMotionArtwork = null,
                        showArtist = false,
                        artistLoading = false,
                        artistError = null,
                        artistMotionArtwork = null,
                        detailReturnTarget = DetailReturnTarget.None
                    )
                }
                refreshAlbumMotionArtwork(page.detail)
            }
            is DetailPage.ArtistPage -> {
                _state.update {
                    it.copy(
                        showArtist = true,
                        artistLoading = false,
                        artistError = null,
                        artistProfile = page.profile,
                        artistMotionArtwork = null,
                        artistListStateKey = page.listStateKey,
                        artistRequestName = page.profile.name,
                        showAlbum = false,
                        albumLoading = false,
                        albumError = null,
                        albumMotionArtwork = null,
                        detailReturnTarget = DetailReturnTarget.None
                    )
                }
                refreshArtistMotionArtwork(page.profile)
                startArtistLore(page.profile)
            }
        }
        return true
    }
    private val playbackGeneration = PlaybackGenerationGuard()
    private val playRequestId: Long
        get() = playbackGeneration.currentGeneration
    private var streamTransitionId: Long = 0L
    private var pendingSeekMs: Long = 0L
    private var queueIndex: Int = -1
    private var loopCurrentQueueOnCompletion: Boolean = false
    private var queueSpaceJob: Job? = null
    private var queuePlaylistExportJob: Job? = null
    private var queuePlaylistExportGeneration: Long = 0L
    private var consecutiveUnavailableLocalSkips: Int = 0
    private val collectionSkipTimestamps = ArrayDeque<Long>()
    private val localLibrarySortFlow = MutableStateFlow(
        startupSettings.interfaceSettings.librarySort to startupSettings.interfaceSettings.librarySortDirection
    )
    private var samplesPlaybackSession: SamplesPlaybackSession? = null
    private var liveRadioQueueSnapshot: PlaybackQueueSnapshot? = null
    private var liveRadioPlayNextPendingIdentities: List<String> = emptyList()
    private var liveRadioRecoveryAttempt = 0
    private var liveRadioSessionRecoveries = 0
    private var liveRadioTriedStreams: Set<String> = emptySet()
    private var liveRadioSiblingStreams: List<String>? = null
    private val liveRadioRepository by lazy { RadioRepository(getApplication()) }
    internal val favoriteRadioStations by lazy { liveRadioRepository.observeFavorites() }
    private var liveRadioArtworkJob: Job? = null
    private var liveRadioPlaybackSaveJob: Job? = null
    private var liveRadioArtwork = ""
    private var deferredPlaybackStartSideEffectsKey: String? = null
    private val videoRebufferPolicy = VideoRebufferPolicy()
    private var videoQualityTrackId: String? = null
    private var resumeShortcutJob: Job? = null
    private var pendingResumeJob: Job? = null
    private var exitingApplication = false
    private val queueRestored = CompletableDeferred<Unit>()
    @Volatile
    private var listeningSignals: com.yasuda.derbis.domain.ListeningSignalProfile? = null
    @Volatile private var smartOrbitPool: SmartOrbitPool = SmartOrbitPool.Empty
    @Volatile private var smartOrbitDiscoveries: List<Track> = emptyList()
    private val smartOrbitMutex = Mutex()
    private var smartOrbitRefreshJob: Job? = null
    private val smartOrbitRefreshMutex = Mutex()
    private var smartOrbitApplied = false
    private val relatedCandidateCache = LinkedHashMap<String, List<Track>>(RELATED_CANDIDATE_CACHE_SEEDS * 2, 0.75f, true)
    private var listenSessionSignificant = false
    private var listenSessionTrack: Track? = null
    private var listenSessionStartedAt = 0L
    private var listenSessionAccumulatedMs = 0L
    private var listenSessionCompleted = false
    private var listenTickElapsedMs = 0L
    private var listenSessionPersistedMs = 0L
    @Volatile private var pendingLastFmToken: String? = null
    private var listenSessionPersistJob: Job? = null
    private var listeningPulseRefreshJob: Job? = null
    private var listeningRecapJob: Job? = null
    private var lastPlaybackSaveJob: Job? = null
    private var lastListeningPulseRefreshMs = 0L
    private val activeDownloadKeys = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    private val activeDownloadTitles = ConcurrentHashMap<String, String>()
    private val activeDownloadTracks = ConcurrentHashMap<String, Track>()
    private val officialMetadataSignal = Channel<Unit>(Channel.CONFLATED)
    private val officialMetadataPending = ConcurrentHashMap<String, Track>()
    private val officialMetadataInFlightKeys = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    private val officialMetadataDeferUntilIdle = AtomicBoolean(false)

    private val homeInteractionGate = HomeInteractionGate()
    private val homeFeedRequestGeneration = AtomicLong(0L)
    private val homeAlbumsRequestGeneration = AtomicLong(0L)
    private val chartsRequestGeneration = AtomicLong(0L)
    private val artistListStateGeneration = AtomicLong(0L)
    private var homeResonanceCommentsJob: Job? = null
    private var homeResonanceCommentsRequestIds: List<String> = emptyList()
    private val homeResonanceCommentsGeneration = AtomicLong(0L)
    private val chartsByRegion = java.util.concurrent.ConcurrentHashMap<String, List<Track>>()
    private val chartsFreshAt = java.util.concurrent.ConcurrentHashMap<String, Long>()

    private fun chartsCacheKey(languageCode: String, regionId: String): String = "$languageCode/$regionId"

    private fun isChartCacheFresh(cacheKey: String, now: Long = System.currentTimeMillis()): Boolean {
        val cachedAt = chartsFreshAt[cacheKey] ?: return false
        return chartsByRegion[cacheKey].orEmpty().isNotEmpty() && now - cachedAt < CHART_CACHE_FRESH_MS
    }
    private val pendingHomeSectionsSnapshot = AtomicReference<List<com.yasuda.derbis.domain.HomeSection>?>(null)
    private val deferredHomeSnapshotApplyScheduled = AtomicBoolean(false)
    @Volatile private var homeScreenActive = false
    @Volatile private var homeAtTop = true
    @Volatile private var homeScrollInProgress = false

    private fun homeStartupWorkPlan(): HomeStartupWorkPlan {
        val playbackPlan = adaptivePlaybackPolicy.current(videoMode = false)
        return HomeStartupWorkPolicy.create(
            lowRam = playbackPlan.lowRam,
            powerConstrained = playbackPlan.powerConstrained
        )
    }

    fun setHomeViewport(scrollInProgress: Boolean, atTop: Boolean) {
        homeAtTop = atTop
        homeScrollInProgress = scrollInProgress
        homeInteractionGate.update(scrollInProgress)
        if (homeScreenActive && canApplyHomeStructuralChanges()) {
            scheduleDeferredHomeSnapshotApply()
        }
    }

    fun onHomeEntered(atTop: Boolean) {
        homeScreenActive = true
        homeAtTop = atTop
        homeScrollInProgress = false
        homeInteractionGate.update(false)
        if (canApplyHomeStructuralChanges()) {
            scheduleDeferredHomeSnapshotApply(waitForIdle = false)
        }
    }

    fun onHomeLeft() {
        homeScreenActive = false
        homeAtTop = true
        homeScrollInProgress = false
        homeInteractionGate.update(false)
    }

    private fun canApplyHomeStructuralChanges(): Boolean {
        return !homeScreenActive || !shouldFreezeHomeStructure(homeScrollInProgress, homeAtTop)
    }

    private fun hasDeferredHomeSnapshots(): Boolean {
        return pendingHomeSectionsSnapshot.get() != null || deferredHomeArtistsSnapshot.get() != null
    }

    private fun scheduleDeferredHomeSnapshotApply(waitForIdle: Boolean = true) {
        if (!homeScreenActive || !canApplyHomeStructuralChanges() || !hasDeferredHomeSnapshots()) return
        if (!deferredHomeSnapshotApplyScheduled.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                if (waitForIdle) awaitHomeUiIdle()
                if (homeScreenActive && canApplyHomeStructuralChanges()) {
                    applyDeferredHomeSnapshots()
                }
            } finally {
                deferredHomeSnapshotApplyScheduled.set(false)
                if (homeScreenActive && canApplyHomeStructuralChanges() && hasDeferredHomeSnapshots()) {
                    scheduleDeferredHomeSnapshotApply()
                }
            }
        }
    }

    private suspend fun applyDeferredHomeSnapshots() {
        val pendingSections = pendingHomeSectionsSnapshot.getAndSet(null)
        val pendingArtists = deferredHomeArtistsSnapshot.getAndSet(null)
        if (pendingSections == null && pendingArtists == null) return
        if (!homeScreenActive || !canApplyHomeStructuralChanges()) {
            pendingSections?.let { pendingHomeSectionsSnapshot.compareAndSet(null, it) }
            pendingArtists?.let { deferredHomeArtistsSnapshot.compareAndSet(null, it) }
            return
        }

        var applied = false
        while (true) {
            val current = _state.value
            val updated = withContext(Dispatchers.Default) {
                val sectionResult = pendingSections?.let { sections ->
                    HomeRefreshStability.mergeSections(
                        previous = current.homeSections,
                        incoming = sections,
                        allowStructuralChanges = true
                    )
                }
                val nextSections = sectionResult?.visible ?: current.homeSections
                val nextArtists = pendingArtists?.takeIf { it.isNotEmpty() } ?: current.homeArtists
                val sectionsChanged = sectionResult?.changed == true
                val artistsChanged = nextArtists != current.homeArtists
                if (!sectionsChanged && !artistsChanged) {
                    current
                } else {
                    val nextTracks = if (sectionsChanged) {
                        nextSections.flatMap { it.tracks }.distinctBy { it.id }.ifEmpty { current.tracks }
                    } else {
                        current.tracks
                    }
                    current.copy(
                        homeSections = nextSections,
                        homeArtists = nextArtists,
                        homeArtistsLoading = if (pendingArtists != null) false else current.homeArtistsLoading,
                        tracks = nextTracks
                    )
                }
            }
            if (updated === current) break
            if (!homeScreenActive || !canApplyHomeStructuralChanges()) {
                pendingSections?.let { pendingHomeSectionsSnapshot.compareAndSet(null, it) }
                pendingArtists?.let { deferredHomeArtistsSnapshot.compareAndSet(null, it) }
                return
            }
            if (_state.compareAndSet(current, updated)) {
                applied = true
                break
            }
        }
        if (applied) persistHomeSnapshot()
    }

    private suspend fun awaitHomeUiIdle(plan: HomeStartupWorkPlan = homeStartupWorkPlan()) {
        homeInteractionGate.awaitIdle(plan.idleWindowMs)
    }

    val state: StateFlow<DerbisUiState> = _state.asStateFlow()
    private val _miniPlayerStudio = MutableStateFlow(MiniPlayerStudioState(settings = startupSettings.miniPlayerStudioSettings))
    val miniPlayerStudio: StateFlow<MiniPlayerStudioState> = _miniPlayerStudio.asStateFlow()
    private val _navigationStudio = MutableStateFlow(NavigationStudioState(settings = startupSettings.navigationStudioSettings))
    val navigationStudio: StateFlow<NavigationStudioState> = _navigationStudio.asStateFlow()

    private val _tabBarEditor = MutableStateFlow(TabBarState(config = startupSettings.tabBarConfig))
    val tabBarEditor: StateFlow<TabBarState> = _tabBarEditor.asStateFlow()

    private val _librarySectionRequest = MutableStateFlow<Pair<String, Long>?>(null)
    val librarySectionRequest: StateFlow<Pair<String, Long>?> = _librarySectionRequest.asStateFlow()
    private val _customThemes = MutableStateFlow(
        DerbisCustomThemes.normalized(startupSettings.customThemes).also(DerbisThemes::setCustomThemes)
    )
    val customThemes: StateFlow<List<DerbisCustomTheme>> = _customThemes.asStateFlow()
    private val _onboardingArtwork = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val onboardingArtwork: StateFlow<Map<String, List<String>>> = _onboardingArtwork.asStateFlow()
    private var onboardingArtworkJob: Job? = null
    private var onboardingArtworkLanguage: String? = null
    val playerController get() = player.controller

    init {
        // Award the lyric line its switch before playback can start, so a listener who turned it on
        // gets it on the very first track of the process rather than the second.
        com.yasuda.derbis.player.LyricStatusLineSettings.update(
            startupSettings.interfaceSettings.statusBarLyrics
        )
        viewModelScope.launch {
            searchEngine.state.collect(::applySearchSnapshot)
        }
        viewModelScope.launch {
            val stored = withContext(Dispatchers.IO) { profilePhotoStore.current() }
            if (stored != null) {
                _state.update {
                    it.copy(profilePhotoPath = stored.absolutePath, profilePhotoVersion = stored.lastModified())
                }
            }
        }
        viewModelScope.launch {
            preferences.lyricsLatencyProfilesFlow.collect { profiles ->
                _state.update { state -> state.copy(lyricsLatencyProfiles = profiles) }
            }
        }
        viewModelScope.launch {
            preferences.lyricsStudioSettingsFlow.collect { settings ->
                if (pendingLyricsStudioWrites == 0 && settings == preferences.lyricsStudioSettings()) {
                    _state.update { state -> state.copy(lyricsStudioSettings = settings) }
                }
            }
        }
        viewModelScope.launch {
            preferences.customThemesFlow.collect { themes ->
                val normalized = DerbisCustomThemes.normalized(themes)
                if (normalized != _customThemes.value) {
                    DerbisThemes.setCustomThemes(normalized)
                    _customThemes.value = normalized
                }
            }
        }
        viewModelScope.launch {
            preferences.homeStudioSettingsFlow.collect { settings ->
                if (pendingHomeStudioWrites == 0 && settings == preferences.homeStudioSettings()) {
                    _state.update { state -> state.copy(homeStudioSettings = settings) }
                }
            }
        }
        viewModelScope.launch {
            preferences.miniPlayerStudioSettingsFlow.collect { settings ->
                if (pendingMiniPlayerStudioWrites == 0 && settings == preferences.miniPlayerStudioSettings()) {
                    _miniPlayerStudio.update { it.copy(settings = settings) }
                }
            }
        }
        viewModelScope.launch {
            preferences.navigationStudioSettingsFlow.collect { settings ->
                if (pendingNavigationStudioWrites == 0 && settings == preferences.navigationStudioSettings()) {
                    _navigationStudio.update { it.copy(settings = settings) }
                }
            }
        }
        viewModelScope.launch {
            preferences.tabBarConfigFlow.collect { config ->
                if (pendingTabBarConfigWrites == 0 && config == preferences.tabBarConfig()) {
                    _tabBarEditor.update { it.copy(config = config) }
                }
            }
        }
        viewModelScope.launch {
            preferences.lyricsProviderOrderingFlow.collect { ordering ->
                _state.update { state -> state.copy(lyricsProviderOrdering = ordering) }
            }
        }
        viewModelScope.launch {
            preferences.videoQualityTargetFlow.collect { target ->
                _state.update { state -> state.copy(videoQualityTarget = target) }
            }
        }
        com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.updateWifiOnly(
            startupSettings.interfaceSettings.motionArtworkWifiOnly || startupSettings.interfaceSettings.dataSaverEnabled
        )
        com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.updateEnabled(
            startupSettings.interfaceSettings.motionArtworkEnabled
        )
        viewModelScope.launch(Dispatchers.IO) {
            applyAutomationSettings(startupSettings.automationSettings, persist = false)
        }
        viewModelScope.launch(Dispatchers.IO) {
            com.yasuda.derbis.feature.recognition.DerbisRecognitionCenter.restoreAudD(
                getApplication<Application>().applicationContext
            )
            resetRecognitionCollector()
            val audDConfigured = DerbisRecognitionCenter.isFallbackConfigured
            val storedNetwork = networkStore.settings()
            val hasProxyPassword = networkStore.hasProxyPassword()
            val storedJamName = preferences.jamDisplayName()
            _state.update {
                it.copy(
                    lastFmConfigured = lastFmScrobbling.isConfigured(),
                    listenBrainzConfigured = listenBrainzScrobbling.isConfigured(),
                    audDConfigured = audDConfigured,
                    recognitionAvailable = DerbisRecognitionCenter.isAvailable,
                    recognitionDeviceCaptureSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                    networkSettings = storedNetwork,
                    networkProxyPasswordSet = hasProxyPassword,
                    jamDisplayName = storedJamName
                )
            }
        }
        observeRecognitionHistory()
        observeFavoriteStore()
        observeJamState()
        observeSimilarSongsSeed()
        observeConnectivity()
        val favorites = favoritesStore.load()
        val favoriteTimestamps = favoritesStore.loadTimestamps()
        val settings = startupSettings
        val repairedRecentSearches = settings.recentSearches
            .map(DerbisPersonalOrbit::withoutVideoArtwork)
            .distinctBy(DerbisPersonalOrbit::identityKey)
            .take(DerbisPersonalOrbit.DISPLAY_LIMIT)
        val instantSnapshot = homeSnapshotCache.load(settings.languageCode)
        val cachedHomeSections = instantSnapshot?.homeSections?.takeIf { it.isNotEmpty() } ?: preferences.loadHomeSections(settings.languageCode)
        val startupHomeSections = DerbisStartupCatalog.repairHomeSections(
            cachedHomeSections.ifEmpty { DerbisStartupCatalog.homeSections(settings.languageCode) },
            settings.languageCode
        )
        val startupHomeTracks = startupHomeSections.flatMap { it.tracks }.distinctBy { it.id }
        val startupHomeArtists = instantSnapshot?.homeArtists
            .orEmpty()
            .filter { artist ->
                artist.name.isNotBlank() &&
                    artist.browseId.isNotBlank() &&
                    artist.thumbnailUrl.isNotBlank() &&
                    artist.officialArtwork
            }
            .distinctBy { it.browseId.lowercase() }
            .take(HOME_ARTIST_SHELF_SIZE)
        val snapshotCharts = instantSnapshot
            ?.takeIf { it.chartRegionId == startupChartRegion.id }
            ?.charts
            .orEmpty()
        val cachedCharts = snapshotCharts.ifEmpty {
            preferences.loadChartTracks(settings.languageCode, startupChartRegion.id)
        }
        val startupCharts = DerbisStartupCatalog.repairTracks(cachedCharts, settings.languageCode)
        if (startupCharts.isNotEmpty()) {
            chartsByRegion[chartsCacheKey(settings.languageCode, startupChartRegion.id)] = startupCharts
        }
        val startupResonanceTracks = instantSnapshot?.resonanceTracks.orEmpty()
        val startupResonanceUpdatedAt = instantSnapshot?.resonanceUpdatedAt ?: 0L
        val startupResonanceComments = instantSnapshot?.resonanceComments.orEmpty()
        val rawCachedOrbitTracks = DerbisStartupCatalog.repairTracks(
            settings.personalOrbitTracks
                .ifEmpty { instantSnapshot?.personalOrbit.orEmpty() }
                .ifEmpty { preferences.loadPersonalOrbitTracks(settings.languageCode) },
            settings.languageCode
        )
        val startupOrbitSeed = mergeTracks(rawCachedOrbitTracks + repairedRecentSearches + favorites, startupHomeTracks + startupCharts)
        val cachedOrbitTracks = DerbisPersonalOrbit.build(
            currentTrack = null,
            recentSearches = repairedRecentSearches,
            favorites = favorites,
            tracks = startupOrbitSeed,
            homeSections = startupHomeSections,
            charts = startupCharts,
            cachedOrbit = rawCachedOrbitTracks,
            limit = DerbisPersonalOrbit.DISPLAY_LIMIT,
            languageCode = settings.languageCode
        )
        val initialTracks = mergeTracks(cachedOrbitTracks + repairedRecentSearches + favorites, startupHomeTracks + startupCharts)
        val startupInstantAlbums = instantAlbumRecommendationsFromTracks(
            primary = repairedRecentSearches + favorites,
            secondary = cachedOrbitTracks + initialTracks,
            limit = HOME_ALBUM_RECOMMENDATION_LIMIT,
            profile = startupSmartProfile
        )
        val startupAlbumState = DerbisUiState(
            languageCode = settings.languageCode,
            recentSearches = repairedRecentSearches,
            personalOrbitTracks = cachedOrbitTracks,
            favorites = favorites,
            homeSections = startupHomeSections,
            charts = startupCharts,
            tracks = initialTracks,
            smartProfile = startupSmartProfile
        )
        val startupAlbums = rankAlbumRecommendations(
            remote = preferences.loadHomeAlbums(settings.languageCode),
            instant = startupInstantAlbums,
            state = startupAlbumState,
            limit = HOME_ALBUM_RECOMMENDATION_LIMIT
        ).ifEmpty { startupInstantAlbums }
        val initialQueue = moodEngine.buildQueue(startupMoods.firstOrNull(), initialTracks)
        val restoredTrack = settings.lastTrack
            ?.copy(streamUrl = "", videoStreamUrl = "")
            ?.let(DerbisPersonalOrbit::withoutVideoArtwork)
        pendingSeekMs = settings.lastPositionMs.coerceAtLeast(0L)
        resolver.setAudioQuality(settings.audioQuality)
        _state.update {
            it.copy(
                favorites = favorites,
                favoriteIds = favorites.map { fav -> fav.id }.toSet(),
                favoriteTimestamps = favoriteTimestamps,
                recentSearches = repairedRecentSearches,
                personalOrbitTracks = cachedOrbitTracks,
                homeSections = startupHomeSections,
                homeAlbums = startupAlbums,
                homeArtists = startupHomeArtists,
                homeResonanceTracks = startupResonanceTracks,
                homeResonanceUpdatedAt = startupResonanceUpdatedAt,
                homeResonanceComments = startupResonanceComments,
                homeArtistsLoading = startupHomeArtists.isEmpty(),
                homeAlbumsLoading = startupAlbums.isEmpty(),
                tracks = initialTracks,
                queue = initialQueue,
                searchResults = initialTracks.take(12),
                charts = startupCharts,
                selectedChartId = startupChartRegion.id,
                isSearching = false,
                isLoadingCharts = startupCharts.isEmpty(),
                cacheReport = repository.cacheReport(),
                userName = settings.userName,
                languageCode = settings.languageCode,
                animationsEnabled = effectiveAnimationsEnabled(settings.animationsEnabled),
                // The loop remains off for new installs because the stored preference defaults false.
                motionArtworkEnabled = settings.motionArtworkEnabled,
                dynamicColor = settings.dynamicColor,
                sponsorBlockEnabled = settings.sponsorBlock,
                skipSilence = settings.skipSilence,
                audioQuality = settings.audioQuality,
                highQualityAudioMode = preferences.highQualityAudioMode(),
                audioNormalization = settings.audioNormalization,
                audioSettings = settings.audioSettings,
                lyricsTranslationEnabled = settings.lyricsTranslationEnabled,
                playbackSpeed = settings.audioSettings.playbackSpeed,
                themePreset = settings.themePreset,
                themeAccent = settings.themeAccent,
                showOnboarding = !settings.onboarded,
                youtubeMusicIntroPending = settings.onboarded && !preferences.youtubeMusicIntroSeen(),
                currentTrack = restoredTrack,
                positionMs = pendingSeekMs,
                durationMs = restoredTrack?.durationMs ?: 0L,
                lyrics = emptyList()
            )
        }
        if (repairedRecentSearches != settings.recentSearches) {
            viewModelScope.launch(Dispatchers.IO) {
                preferences.saveRecentSearches(repairedRecentSearches)
            }
        }
        val fallbackQueue = restoredTrack
            ?.let { track -> (listOf(track) + initialQueue).distinctBy { playbackIdentity(it) } }
            .orEmpty()
        val fallbackIndex = restoredTrack
            ?.let { target -> fallbackQueue.indexOfFirst { samePlayableTrack(it, target) } }
            ?.takeIf { it >= 0 }
            ?: -1
        viewModelScope.launch {
            val restoreTransitionId = streamTransitionId
            val restoredStation = withContext(Dispatchers.IO) {
                val persistentEndless = preferences.isEndlessListeningEnabled()
                queueEngine.restore(
                    fallbackTracks = fallbackQueue,
                    fallbackIndex = fallbackIndex,
                    fallbackPositionMs = pendingSeekMs,
                    fallbackRepeatMode = RepeatMode.Off,
                    fallbackShuffleEnabled = false,
                    fallbackRadioEnabled = persistentEndless
                )
                if (queueEngine.state.value.radioEnabled != persistentEndless) {
                    queueEngine.setRadioEnabled(persistentEndless)
                }
                liveRadioRepository.playbackStation()
            }
            if (restoredStation != null && streamTransitionId == restoreTransitionId && !player.isPlaying) {
                selectLiveRadioStation(restoredStation, playWhenReady = false)
            }
            launch {
                queueEngine.state
                    .map { it.tracks }
                    .distinctUntilChanged()
                    .collectLatest { tracks -> refreshLocalQueueAvailability(tracks) }
            }
            queueEngine.state.collect { queueSnapshot ->
                val previousIndex = queueIndex
                queueIndex = queueSnapshot.currentIndex
                val currentPersisted = queueSnapshot.currentTrack
                val externalSelectionChanged = previousIndex != queueSnapshot.currentIndex
                if ((!_state.value.isPlaying || externalSelectionChanged) && !_state.value.isResolving && currentPersisted != null) {
                    pendingSeekMs = queueSnapshot.positionMs
                }
                _state.update { current ->
                    val synchronizeCurrent = !current.isResolving && (!current.isPlaying || externalSelectionChanged)
                    current.copy(
                        queue = queueSnapshot.tracks,
                        automaticQueueTrackKeys = queueEngine.automaticTrackKeys(),
                        activeQueueSpaceId = queueSnapshot.spaceId,
                        queueCurrentIndex = queueSnapshot.currentIndex,
                        queueUndoAvailable = queueSnapshot.undoAvailable,
                        queueHistoryCount = queueSnapshot.history.size,
                        repeatMode = queueSnapshot.repeatMode,
                        shuffleEnabled = queueSnapshot.shuffleEnabled,
                        radioEnabled = queueSnapshot.radioEnabled,
                        currentTrack = if (synchronizeCurrent) playbackTrackAfterQueueSync(current.currentTrack, currentPersisted) else current.currentTrack,
                        positionMs = if (synchronizeCurrent) queueSnapshot.positionMs else current.positionMs,
                        durationMs = if (synchronizeCurrent) currentPersisted?.durationMs ?: current.durationMs else current.durationMs
                    )
                }
                if (externalSelectionChanged && currentPersisted != null && !_state.value.isResolving) {
                    lyricsVersionsJob?.cancel()
                    lyricsJob?.cancel()
                    lyricsRequestGeneration += 1L
                    lyricsTrackId = ""
                    _state.update {
                        it.copy(
                            lyrics = emptyList(),
                            lyricsSections = emptyList(),
                            lyricsSynced = false,
                            lyricsProvider = "",
                            lyricsLoading = true,
                            lyricsVersions = emptyList(),
                            lyricsVersionsLoading = false,
                            intelligenceSummary = com.yasuda.derbis.domain.DerbisIntelligenceSummary()
                        )
                    }
                    fetchLyrics(currentPersisted)
                }
                // A crossfade advances the persistent queue as soon as its incoming deck starts.
                // Refresh compact surfaces from that same atomic selection, rather than waiting for
                // the outgoing primary deck to reach the end of its runtime.
                if (externalSelectionChanged && currentPersisted != null) updateWidget()
                queueRestored.complete(Unit)
            }
        }
        sleepTimerCollectorJob?.cancel()
        sleepTimerCollectorJob = viewModelScope.launch {
            PlaybackService.sleepTimerStateFlow.collect { timerState ->
                _state.update { current ->
                    when (timerState) {
                        is PlaybackSleepTimerState.Disabled -> current.copy(
                            sleepTimerMinutes = 0,
                            sleepTimerEndOfTrack = false,
                            sleepTimerDeadlineElapsedRealtimeMs = 0L,
                            sleepTimerTotalMs = 0L,
                            sleepTimerFadeMs = 0L
                        )
                        is PlaybackSleepTimerState.Countdown -> current.copy(
                            sleepTimerMinutes = ((timerState.totalMs + 59_999L) / 60_000L).toInt(),
                            sleepTimerEndOfTrack = false,
                            sleepTimerDeadlineElapsedRealtimeMs = timerState.deadlineElapsedRealtimeMs,
                            sleepTimerTotalMs = timerState.totalMs,
                            sleepTimerFadeMs = timerState.fadeMs
                        )
                        is PlaybackSleepTimerState.EndOfTrack -> current.copy(
                            sleepTimerMinutes = 0,
                            sleepTimerEndOfTrack = true,
                            sleepTimerDeadlineElapsedRealtimeMs = 0L,
                            sleepTimerTotalMs = 0L,
                            sleepTimerFadeMs = 0L
                        )
                    }
                }
            }
        }
        player.setSkipSilence(settings.skipSilence)
        player.setPremiumAudioSettings(settings.audioSettings, settings.audioNormalization)
        player.setPlayback(settings.audioSettings.playbackSpeed, settings.audioSettings.pitch)
        player.onCompletion = { onTrackCompleted() }
        player.onRecoverableStreamError = { track, positionMs, videoMode, playWhenReady, errorMessage ->
            if (track.isLiveRadio()) {
                recoverLiveRadioStream(track, playWhenReady, errorMessage)
            } else {
                recoverPlaybackStream(track, positionMs, videoMode, playWhenReady, errorMessage)
            }
        }
        player.onVideoStall = { onVideoMidPlayStall() }
        player.onUnavailableRemoteTrack = { track -> skipUnavailableCollectionTrack(track) }
        player.onPersonalCollectionError = { denial ->
            if (denial != null) {
                val message = com.yasuda.derbis.ui.i18n.DerbisPersonalCollectionCatalog.forCode(_state.value.languageCode)
                    .error(com.yasuda.derbis.data.collections.CollectionSyncError.from(denial))
                _state.update { it.copy(playerError = message) }
            }
        }
        player.onError = { errorMsg ->
            val current = _state.value.currentTrack
            val liveRadioStation = _state.value.liveRadioStation
            if (current?.isLiveRadio() == true && liveRadioStation != null) {
                val playbackIntended = _state.value.isPlaying || _state.value.isResolving
                tryLiveRadioSiblingStream(liveRadioStation, playWhenReady = playbackIntended, errorMessage = errorMsg)
            } else {
                if (current?.isLiveRadio() != true) {
                    current?.takeUnless(::isLocalPlaybackTrack)?.let { resolver.invalidate(it, _state.value.isVideoMode) }
                }
                val message = if (current?.isPersonalCollectionTrack() == true) {
                    personalCollectionPlaybackError()
                } else if (current?.isLiveRadio() == true) {
                    liveRadioUnavailableMessage()
                } else {
                    cleanPlaybackError(errorMsg)
                }
                _state.update {
                    it.copy(
                        playerError = message,
                        isPlaying = false,
                        isResolving = false,
                        liveRadioReconnectAttempt = 0
                    )
                }
            }
        }
        viewModelScope.launch {
            PlaybackService.liveRadioMetadataFlow.collect { metadata ->
                val snapshot = _state.value
                val station = snapshot.liveRadioStation ?: return@collect
                val nowPlaying = liveRadioNowPlaying(
                    metadata = metadata,
                    stationName = station.name,
                    advertisementLabel = DerbisLiveRadioCatalog.advertisement(snapshot.languageCode)
                )
                if (nowPlaying != snapshot.liveRadioNowPlaying) {
                    _state.update { current ->
                        if (current.liveRadioStation?.uuid == station.uuid) current.copy(liveRadioNowPlaying = nowPlaying) else current
                    }
                }
            }
        }
        viewModelScope.launch {
            try {
                val pins = speedDialStore.load()
                _state.update { it.copy(speedDialPins = pins) }
            } finally {
                speedDialLoaded.complete(Unit)
            }
        }
        val followedLoadGeneration = followedArtistsGeneration
        viewModelScope.launch(Dispatchers.IO) {
            val followed = followedArtistsStore.load()
            withContext(Dispatchers.Main) {
                if (followedArtistsGeneration == followedLoadGeneration) applyFollowedArtists(followed)
            }
        }
        startTicker()
        observeQueueSpaces()
        observeLocalLibrary()
        observeDownloads()
        observeSmartOfflineSettings()
        observeDownloadTasks()
        observeDownloadBatches()
        loadPlaylists()
        loadExcludedArtists()
        loadRecommendationFeedback()
        loadAmbientSettings()
        refreshForgottenFavorites()
        viewModelScope.launch(Dispatchers.Default) { consumeOfficialMetadataQueue() }
        viewModelScope.launch(Dispatchers.IO) {
            val backfilled = listeningPulseStore.ensureLifetimeBackfill()
            if (backfilled) {
                listeningRecapRepository.invalidateCache()
                if (_state.value.showListeningRecap) {
                    withContext(Dispatchers.Main) {
                        refreshListeningRecap(force = true)
                    }
                }
                if (_state.value.listeningDnaPeriod == ListeningDnaPeriod.AllTime) {
                    refreshListeningDna(ListeningDnaPeriod.AllTime)
                }
            }
        }
        refreshListeningPulse(force = true)
        scheduleColdStartRefresh(initialTracks)
        DerbisWidgetBridge.onToggle = { togglePlay() }
        DerbisWidgetBridge.onNext = { next() }
        DerbisWidgetBridge.onPrevious = { previous() }
        updateWidget()
        refreshHomeResonanceComments(startupResonanceTracks)
    }

    private fun observeDownloadBatches() {
        viewModelScope.launch {
            offlineDownloadTasksDao.observeBatches().collectLatest { rows ->
                val batches = rows.map { row ->
                    BatchDownload(
                        key = row.batchKey,
                        kind = batchDownloadKindOf(row.batchKind),
                        title = row.batchTitle,
                        artworkUrl = row.batchArtworkUrl,
                        total = row.total,
                        completed = row.completed,
                        failed = row.failed,
                        active = row.active,
                        progress = batchDownloadProgress(row.total, row.progressSum),
                        state = batchDownloadState(row.total, row.completed, row.failed, row.active, row.progressSum)
                    )
                }
                _state.update { it.copy(downloadBatches = batches) }
            }
        }
    }

    private fun observeDownloadTasks() {
        viewModelScope.launch {
            offlineDownloadTasksDao.observeActive().collectLatest { tasks ->
                val domainTasks = tasks.map { task ->
                    OfflineDownloadTask(
                        taskKey = task.taskKey,
                        trackId = task.trackId,
                        title = task.title,
                        artist = task.artist,
                        state = task.state,
                        progress = task.progress,
                        error = task.error
                    )
                }
                val runningTasks = domainTasks.filter { it.state in setOf("QUEUED", "RUNNING", "RETRYING") }
                val ids = runningTasks.mapTo(linkedSetOf()) { it.taskKey }
                val progress = runningTasks.associate { it.taskKey to it.progress.coerceIn(0, 99) }
                val titles = runningTasks.associate { it.taskKey to it.title.ifBlank { "brano" } }
                _state.update {
                    it.copy(
                        downloadQueue = domainTasks,
                        offlineQueueSize = runningTasks.size,
                        isOfflineExporting = runningTasks.isNotEmpty(),
                        downloadingTrackIds = ids,
                        downloadProgressByTrackId = progress,
                        downloadTitleByTrackId = titles
                    )
                }
            }
        }
    }

    private fun applyFollowedArtists(artists: List<FollowedArtist>) {
        val keys = buildSet {
            artists.forEach { artist ->
                if (artist.browseId.isNotBlank()) add(artist.browseId)
                add(artist.name.trim().lowercase())
            }
        }
        _state.update { it.copy(followedArtists = artists, followedArtistKeys = keys) }
    }

    fun toggleSpeedDialTrack(track: Track) {
        SpeedDial.song(track, System.currentTimeMillis())?.let(::toggleSpeedDialPin)
    }

    fun toggleSpeedDialAlbum(album: AlbumHit) {
        SpeedDial.album(album, System.currentTimeMillis())?.let(::toggleSpeedDialPin)
    }

    fun toggleSpeedDialArtist(name: String, browseId: String, artworkUrl: String) {
        SpeedDial.artist(name, browseId, artworkUrl, System.currentTimeMillis())?.let(::toggleSpeedDialPin)
    }

    fun toggleSpeedDialPlaylist(playlist: com.yasuda.derbis.domain.Playlist) {
        SpeedDial.playlist(playlist, System.currentTimeMillis())?.let(::toggleSpeedDialPin)
    }

    fun removeSpeedDialPin(key: String) = mutateSpeedDial { pins -> SpeedDial.remove(pins, key) }

    fun reorderSpeedDial(orderedKeys: List<String>) = mutateSpeedDial { pins -> SpeedDial.reorder(pins, orderedKeys) }

    fun openSpeedDialPin(pin: SpeedDialPin) {
        when (pin.kind) {
            SpeedDialKind.SONG -> pin.track?.let { track ->
                val current = _state.value
                if (!current.isVideoMode && current.currentTrack?.id == track.id) togglePlay() else playAudioFrom(listOf(track), track)
            }
            SpeedDialKind.ALBUM -> pin.album?.let(::openAlbum)
            SpeedDialKind.ARTIST -> openArtistReference(
                name = pin.title,
                browseId = SpeedDial.artistBrowseId(pin),
                artworkHint = pin.artworkUrl
            )
            SpeedDialKind.PLAYLIST -> openPlaylist(pin.targetId)
        }
    }

    private fun toggleSpeedDialPin(pin: SpeedDialPin) = mutateSpeedDial { pins -> SpeedDial.toggle(pins, pin) }

    private fun pruneMissingLocalSpeedDialPins(localIds: Set<String>) {
        mutateSpeedDial { pins -> SpeedDial.withoutMissingLocalTracks(pins, localIds) }
    }

    private fun mutateSpeedDial(transform: (List<SpeedDialPin>) -> List<SpeedDialPin>) {
        viewModelScope.launch {
            speedDialLoaded.await()
            val before = _state.value.speedDialPins
            val after = SpeedDial.sanitize(transform(before))
            if (after == before) return@launch
            _state.update { it.copy(speedDialPins = after) }
            speedDialStore.save { _state.value.speedDialPins }
        }
    }

    fun toggleFollowArtist() {
        val profile = _state.value.artistProfile ?: return
        val browseId = profile.browseId.trim()
        if (browseId.isBlank()) return
        val name = profile.name.trim()
        if (name.isBlank()) return
        toggleFollowArtistFor(browseId, name, profile.thumbnailUrl)
    }

    /**
     * Follow/unfollow an artist from any surface (e.g. the Library artist list). The library
     * derives artists from favorites/playlists that may have no catalog id, so a blank browseId
     * follows by name only — sameArtist() handles both.
     */
    fun toggleFollowArtistFor(browseId: String, name: String, thumbnailUrl: String) {
        val id = browseId.trim()
        val who = name.trim()
        if (who.isBlank()) return
        val current = _state.value.followedArtists
        val exists = current.any { sameArtist(it, id, who) }
        val updated = if (exists) {
            current.filterNot { sameArtist(it, id, who) }
        } else {
            listOf(FollowedArtist(id, who, thumbnailUrl, System.currentTimeMillis())) +
                current.filterNot { it.browseId.isBlank() && it.name.equals(who, ignoreCase = true) }
        }
        followedArtistsGeneration++
        val mutationGeneration = followedArtistsGeneration
        applyFollowedArtists(updated)
        followedArtistsJob?.cancel()
        followedArtistsJob = viewModelScope.launch(Dispatchers.IO) {
            persistFollowedArtistMutation(updated, current, exists, id, who, mutationGeneration)
        }
    }

    private suspend fun persistFollowedArtistMutation(
        updated: List<FollowedArtist>,
        previous: List<FollowedArtist>,
        wasFollowing: Boolean,
        browseId: String,
        name: String,
        mutationGeneration: Long
    ) {
        followedArtistsStore.save(updated)
        if (mutationGeneration != followedArtistsGeneration) return
        if (wasFollowing) {
            previous.filter { sameArtist(it, browseId, name) }
                .forEach { followedArtistsStore.clearKnownReleases(it.key) }
        } else if (_state.value.interfaceSettings.releaseNotificationsEnabled) {
            seedFollowedArtistReleaseBaseline(browseId, name, mutationGeneration)
        }
        if (mutationGeneration != followedArtistsGeneration) return
        if (updated.isEmpty() || !_state.value.interfaceSettings.releaseNotificationsEnabled) {
            ReleaseRadarWorker.cancel(derbisContext)
        } else {
            ReleaseRadarWorker.schedule(derbisContext)
        }
        withContext(Dispatchers.Main) { loadReleaseRadar() }
    }

    private suspend fun seedFollowedArtistReleaseBaseline(browseId: String, name: String, mutationGeneration: Long) {
        val currentProfile = try {
            artistRepository.profile(browseId, name)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.w(error, "Release radar baseline fetch failed for %s", name)
            null
        }
        if (currentProfile != null && mutationGeneration == followedArtistsGeneration) {
            val baseline = (currentProfile.albums + currentProfile.singles)
                .flatMapTo(linkedSetOf(), ReleaseRadarPolicy::identityKeys)
            followedArtistsStore.saveKnownReleases(browseId, baseline)
        }
    }

    private fun sameArtist(artist: FollowedArtist, browseId: String, name: String): Boolean =
        artist.browseId == browseId || (artist.browseId.isBlank() && artist.name.equals(name, ignoreCase = true))

    private fun scheduleColdStartRefresh(initialTracks: List<Track>) {
        val appContext = getApplication<Application>().applicationContext
        val orbitSeed = _state.value.personalOrbitTracks.take(DerbisPersonalOrbit.DISPLAY_LIMIT)
        val playbackPlan = adaptivePlaybackPolicy.current(videoMode = false)
        val playbackWarmPlan = StartupPlaybackWarmPolicy.create(
            lowRam = playbackPlan.lowRam,
            powerConstrained = playbackPlan.powerConstrained,
            preferredConcurrency = playbackPlan.concurrency
        )
        val startupPlan = homeStartupWorkPlan()

        if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
            viewModelScope.launch(Dispatchers.IO) {
                delay(playbackWarmPlan.delayMs)
                awaitHomeUiIdle(startupPlan)
                if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return@launch
                resolver.warmNetwork()
                if (!playbackPlan.lowRam && !playbackPlan.powerConstrained) {
                    resolver.warmPlaybackSecurity()
                }
                val hot = (orbitSeed.take(1) + initialTracks.take(playbackWarmPlan.trackCount))
                    .filter { it.id.isNotBlank() || it.videoUrl.isNotBlank() || it.title.isNotBlank() }
                    .distinctBy { playbackIdentity(it) }
                    .take(playbackWarmPlan.trackCount)
                warmTracks(
                    tracks = hot,
                    concurrency = playbackWarmPlan.concurrency,
                    delayStepMs = playbackPlan.staggerMs,
                    prime = true,
                    respectHomeScroll = true
                )
            }
        }

        if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings) && orbitSeed.isNotEmpty()) {
            viewModelScope.launch {
                delay(startupPlan.secondaryStartDelayMs)
                awaitHomeUiIdle(startupPlan)
                if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return@launch
                DerbisArtworkCache.preloadPriority(appContext, orbitSeed, DerbisPersonalOrbit.DISPLAY_LIMIT)
                warmPersistentOrbit(orbitSeed, DerbisPersonalOrbit.DISPLAY_LIMIT, persist = false)
            }
        }
        refreshMissingOfficialOrbitArtwork(orbitSeed, deferUntilHomeIdle = true)

        viewModelScope.launch {
            delay(startupPlan.homeFeedStartDelayMs)
            loadHomeFeed(deferUntilHomeIdle = true)
            homeFeedJob?.join()
            refreshHomeResonanceIfStale()
        }
        viewModelScope.launch {
            delay(450L)
            prefetchChartRegions(_state.value.selectedChartId)
        }
        viewModelScope.launch {
            delay(1_200L)
            awaitHomeUiIdle(startupPlan)
            warmChartRegionMemoryCache()
        }
        viewModelScope.launch {
            if (_state.value.charts.isNotEmpty()) delay(350L)
            loadCharts(deferUntilHomeIdle = false)
        }
        viewModelScope.launch {
            delay(3_200L)
            awaitHomeUiIdle(startupPlan)
            checkForUpdates(silent = true)
            loadReleaseRadar(deferUntilHomeIdle = true)
        }
    }

    private fun warmPersistentOrbit(tracks: List<Track>, limit: Int, persist: Boolean = false) {
        val limited = tracks.take(limit.coerceAtLeast(1))
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val languageCode = _state.value.languageCode
            if (persist) preferences.savePersonalOrbitTracks(limited, languageCode)
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings) && limited.isNotEmpty()) {
                DerbisArtworkCache.cachePersistent(appContext, limited, limited.size)
            }
        }
    }

    private fun persistHomeSnapshot() {
        val languageCode = _state.value.languageCode
        homeSnapshotJob?.cancel()
        homeSnapshotJob = viewModelScope.launch(Dispatchers.IO) {
            delay(280L)
            if (_state.value.languageCode == languageCode) persistHomeSnapshotSync(languageCode)
        }
    }

    private fun persistHomeSnapshotSync(languageCode: String) {
        val normalizedLanguage = DerbisLanguageCatalog.normalize(languageCode)
        val snapshot = _state.value
        if (snapshot.languageCode != normalizedLanguage) return
        homeSnapshotCache.save(
            languageCode = normalizedLanguage,
            homeSections = pendingHomeSectionsSnapshot.get() ?: snapshot.homeSections,
            chartRegionId = snapshot.selectedChartId,
            charts = snapshot.charts,
            personalOrbit = snapshot.personalOrbitTracks,
            homeArtists = deferredHomeArtistsSnapshot.get() ?: snapshot.homeArtists,
            resonanceTracks = snapshot.homeResonanceTracks,
            resonanceUpdatedAt = snapshot.homeResonanceUpdatedAt,
            resonanceComments = snapshot.homeResonanceComments
        )
    }

    @Synchronized
    fun refreshHomeResonanceComments(tracks: List<Track> = _state.value.homeResonanceTracks) {
        val snapshot = _state.value
        if (!snapshot.interfaceSettings.showResonance) {
            homeResonanceCommentsJob?.cancel()
            homeResonanceCommentsJob = null
            homeResonanceCommentsRequestIds = emptyList()
            homeResonanceCommentsGeneration.incrementAndGet()
            return
        }
        val requestIds = homeResonanceCommentVideoIds(tracks)
        if (requestIds != homeResonanceCommentVideoIds(snapshot.homeResonanceTracks)) return

        val retainedComments = resonanceCommentsForTracks(tracks, snapshot.homeResonanceComments)
        if (retainedComments != snapshot.homeResonanceComments) {
            _state.update { state ->
                if (requestIds != homeResonanceCommentVideoIds(state.homeResonanceTracks)) state else state.copy(
                    homeResonanceComments = resonanceCommentsForTracks(
                        state.homeResonanceTracks,
                        state.homeResonanceComments
                    )
                )
            }
            persistHomeSnapshot()
        }

        if (homeResonanceCommentsJob?.isActive == true && homeResonanceCommentsRequestIds == requestIds) return
        val generation = homeResonanceCommentsGeneration.incrementAndGet()
        homeResonanceCommentsRequestIds = requestIds
        val candidates = homeResonanceCommentsToRefresh(
            tracks = tracks,
            comments = retainedComments,
            nowMs = System.currentTimeMillis(),
            ttlMs = HOME_RESONANCE_COMMENTS_TTL_MS
        )
        if (candidates.isEmpty()) {
            homeResonanceCommentsJob = null
            return
        }

        homeResonanceCommentsJob = viewModelScope.replaceHomeResonanceCommentsJob(homeResonanceCommentsJob) {
            candidates.forEach { track ->
                if (!isActive || !isHomeResonanceCommentsRequestCurrent(requestIds, generation)) {
                    return@replaceHomeResonanceCommentsJob
                }
                val cached = retainedComments[track.id]

                _state.update { state ->
                    if (generation != homeResonanceCommentsGeneration.get()) state else state.withHomeResonanceComment(
                        requestIds,
                        track.id
                    ) { current ->
                        (current ?: ResonanceCommentSnippet(videoId = track.id)).copy(
                            isLoading = current?.hasComment != true && current?.disabled != true,
                            hasError = false
                        )
                    }
                }

                val result = try {
                    youtubeCommentsRepository.initial(track.id, forceRefresh = false)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    YoutubeCommentsResult.Failed(e)
                }

                if (!isActive || !isHomeResonanceCommentsRequestCurrent(requestIds, generation)) {
                    return@replaceHomeResonanceCommentsJob
                }
                val snippet = when (result) {
                    is YoutubeCommentsResult.Available -> {
                        val top = result.page.items.firstOrNull()
                        ResonanceCommentSnippet(
                            videoId = track.id,
                            countText = result.page.countText,
                            author = top?.author.orEmpty(),
                            authorAvatarUrl = top?.authorAvatarUrl.orEmpty(),
                            text = top?.text.orEmpty(),
                            likeCountText = top?.likeCountText.orEmpty(),
                            isLoading = false,
                            disabled = result.page.commentsDisabled,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    }
                    YoutubeCommentsResult.Disabled -> {
                        ResonanceCommentSnippet(
                            videoId = track.id,
                            disabled = true,
                            isLoading = false,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    }
                    is YoutubeCommentsResult.Failed -> {
                        (cached ?: ResonanceCommentSnippet(videoId = track.id)).copy(
                            hasError = true,
                            isLoading = false
                        )
                    }
                }

                _state.update { state ->
                    if (generation != homeResonanceCommentsGeneration.get()) state else state.withHomeResonanceComment(
                        requestIds,
                        track.id
                    ) { snippet }
                }
            }
            if (isHomeResonanceCommentsRequestCurrent(requestIds, generation)) persistHomeSnapshot()
        }
    }

    private fun isHomeResonanceCommentsRequestCurrent(videoIds: List<String>, generation: Long): Boolean {
        return generation == homeResonanceCommentsGeneration.get() &&
            _state.value.interfaceSettings.showResonance &&
            videoIds == homeResonanceCommentVideoIds(_state.value.homeResonanceTracks)
    }

    private fun refreshHomeResonanceIfStale() {
        val initial = _state.value
        if (isHomeResonanceFresh(initial, System.currentTimeMillis())) {
            refreshHomeResonanceComments(initial.homeResonanceTracks)
            return
        }
        if (homeResonanceJob?.isActive == true) return
        val languageCode = initial.languageCode
        homeResonanceJob = viewModelScope.launch(Dispatchers.Default) {
            val source = _state.value
            if (source.languageCode != languageCode) return@launch
            val resolved = buildHomeResonanceTracks(source)
            if (resolved.isEmpty()) return@launch
            val updatedAt = System.currentTimeMillis()
            var changed = false
            _state.update { current ->
                if (current.languageCode != languageCode || isHomeResonanceFresh(current, updatedAt)) {
                    current
                } else {
                    changed = current.homeResonanceTracks != resolved || current.homeResonanceUpdatedAt != updatedAt
                    current.copy(
                        homeResonanceTracks = resolved,
                        homeResonanceUpdatedAt = updatedAt,
                        homeResonanceComments = resonanceCommentsForTracks(
                            resolved,
                            current.homeResonanceComments
                        )
                    )
                }
            }
            if (changed) persistHomeSnapshot()
            refreshHomeResonanceComments(resolved)
        }
    }

    private fun isHomeResonanceFresh(state: DerbisUiState, now: Long): Boolean {
        return state.homeResonanceTracks.isNotEmpty() &&
            state.homeResonanceUpdatedAt > 0L &&
            now - state.homeResonanceUpdatedAt < HOME_RESONANCE_REFRESH_INTERVAL_MS
    }

    fun refreshHomeArtists() {
        if (!HomeOfflinePolicy.shouldAttemptRemoteRefresh(_state.value.isDeviceOffline)) {
            homeArtistsJob?.cancel()
            _state.update { current ->
                if (current.homeArtistsLoading) current.copy(homeArtistsLoading = false) else current
            }
            return
        }

        val startupSnapshot = _state.value
        homeArtistsJob?.cancel()
        homeArtistsJob = viewModelScope.launch(Dispatchers.IO) {
            val plan = buildHomeArtistPlan(startupSnapshot)
            val visibleArtists = visibleHomeArtists(startupSnapshot, plan)
            val fingerprint = homeArtistFingerprint(plan.languageCode, plan.orderedCandidates)

            if (fingerprint == homeArtistsFingerprint && visibleArtists.size >= HOME_ARTIST_SHELF_SIZE) {
                return@launch
            }
            homeArtistsFingerprint = fingerprint

            val freezeVisibleShelf = visibleArtists.size >= HOME_ARTIST_SHELF_SIZE
            val startupPlan = homeStartupWorkPlan()
            prepareHomeArtistResolution(
                languageCode = plan.languageCode,
                visibleArtists = visibleArtists,
                freezeVisibleShelf = freezeVisibleShelf,
                startupPlan = startupPlan
            )

            val resolved = resolveHomeArtistShelf(
                plan = plan,
                visibleArtists = visibleArtists,
                fingerprint = fingerprint,
                freezeVisibleShelf = freezeVisibleShelf
            )
            if (
                !isActive ||
                homeArtistsFingerprint != fingerprint ||
                _state.value.languageCode != plan.languageCode
            ) {
                return@launch
            }

            val finalArtists = resolved.values.take(HOME_ARTIST_SHELF_SIZE)
            if (freezeVisibleShelf) {
                finishFrozenHomeArtistRefresh(plan.languageCode, finalArtists)
                return@launch
            }

            deferredHomeArtistsSnapshot.set(null)
            _state.update { current ->
                if (current.languageCode == plan.languageCode) {
                    current.copy(
                        homeArtists = finalArtists,
                        homeArtistsLoading = false
                    )
                } else {
                    current
                }
            }
            persistHomeSnapshotSync(plan.languageCode)
        }
    }

    private suspend fun buildHomeArtistPlan(startupSnapshot: DerbisUiState): HomeArtistPlan {
        val languageCode = DerbisLanguageCatalog.normalize(startupSnapshot.languageCode)
        val localizedSeedNames = (
            DerbisContentLocales.artistSuggestions(languageCode) + GLOBAL_HOME_ARTIST_FALLBACKS
        ).distinctBy(::artistIdentityKey)
        val localizedSeedKeys = localizedSeedNames
            .map(::artistIdentityKey)
            .filter { it.isNotBlank() }
            .toSet()
        val blockedArtistKeys = if (languageCode == "it") {
            emptySet()
        } else {
            DerbisContentLocales.artistSuggestions("it")
                .map(::artistIdentityKey)
                .filter { it.isNotBlank() }
                .toSet()
        }

        val candidates = LinkedHashMap<String, HomeArtistCandidate>()
        val trustedArtistKeys = LinkedHashSet<String>()
        fun addCandidate(nameValue: String, browseIdValue: String) {
            val browseId = browseIdValue.trim()
            val cleanName = nameValue.trim()
            val name = if (DerbisContentLocales.isArtistSuggestionForLanguage(cleanName, languageCode)) {
                cleanName
            } else {
                primaryArtistSegment(cleanName).ifBlank { cleanName }
            }
            val identity = artistIdentityKey(name)
            if (name.length < 2 || identity.isBlank() || !isArtistShelfNameEligible(name)) return
            if (identity in blockedArtistKeys && identity !in localizedSeedKeys) return
            trustedArtistKeys += identity
            val existing = candidates[identity]
            if (existing == null || existing.browseId.isBlank() && browseId.isNotBlank()) {
                candidates[identity] = HomeArtistCandidate(name, browseId)
            }
        }

        localizedSeedNames.forEach { name -> addCandidate(name, "") }
        listeningPulseStore.personalizedArtists(limit = HOME_ARTIST_HISTORY_LIMIT)
            .filter { ranked ->
                DerbisContentLocales.isArtistSuggestionForLanguage(ranked.name, languageCode)
            }
            .forEach { ranked -> addCandidate(ranked.name, ranked.browseId) }

        homeArtistFeedTracks(startupSnapshot, languageCode).forEach { track ->
            addCandidate(track.artist, track.artistBrowseIds.firstOrNull().orEmpty())
        }
        if (languageCode != "en") {
            homeArtistPersonalTracks(startupSnapshot, languageCode).forEach { track ->
                addCandidate(track.artist, track.artistBrowseIds.firstOrNull().orEmpty())
            }
        }

        return HomeArtistPlan(
            languageCode = languageCode,
            orderedCandidates = candidates.values.take(HOME_ARTIST_CANDIDATE_LIMIT),
            trustedArtistKeys = trustedArtistKeys,
            blockedArtistKeys = blockedArtistKeys
        )
    }

    private fun homeArtistFeedTracks(
        state: DerbisUiState,
        languageCode: String
    ): Sequence<Track> {
        return buildList {
            state.homeSections.forEach { section -> addAll(section.tracks) }
            addAll(state.charts)
        }
            .asSequence()
            .filter(DerbisPersonalOrbit::isReliableMusicCandidate)
            .filter { track ->
                languageCode == "en" || DerbisPersonalOrbit.isLanguagePreferred(track, languageCode)
            }
            .distinctBy(DerbisPersonalOrbit::identityKey)
    }

    private fun homeArtistPersonalTracks(
        state: DerbisUiState,
        languageCode: String
    ): Sequence<Track> {
        return buildList {
            addAll(state.recentListens)
            addAll(state.personalOrbitTracks)
            addAll(state.favorites)
            state.currentTrack?.let(::add)
        }
            .asSequence()
            .filter(DerbisPersonalOrbit::isReliableMusicCandidate)
            .filter { track -> DerbisPersonalOrbit.isLanguagePreferred(track, languageCode) }
            .distinctBy(DerbisPersonalOrbit::identityKey)
    }

    private fun homeArtistFingerprint(
        languageCode: String,
        candidates: List<HomeArtistCandidate>
    ): String {
        return buildString {
            append(languageCode)
            append('|')
            append(candidates.joinToString("|") { candidate ->
                "${candidate.browseId.lowercase()}:${artistIdentityKey(candidate.name)}"
            })
        }
    }

    private fun visibleHomeArtists(
        startupSnapshot: DerbisUiState,
        plan: HomeArtistPlan
    ): List<ArtistHit> {
        return startupSnapshot.homeArtists
            .filter { hit ->
                isTrustedHomeArtistHit(
                    hit = hit,
                    trustedArtistKeys = plan.trustedArtistKeys,
                    blockedArtistKeys = plan.blockedArtistKeys
                )
            }
            .distinctBy { it.browseId.lowercase() }
            .take(HOME_ARTIST_SHELF_SIZE)
    }

    private fun isTrustedHomeArtistHit(
        hit: ArtistHit,
        trustedArtistKeys: Set<String>,
        blockedArtistKeys: Set<String>
    ): Boolean {
        val identity = artistIdentityKey(hit.name)
        return hit.name.isNotBlank() &&
            hit.thumbnailUrl.isNotBlank() &&
            hit.browseId.isNotBlank() &&
            hit.officialArtwork &&
            identity in trustedArtistKeys &&
            identity !in blockedArtistKeys &&
            isArtistShelfNameEligible(hit.name)
    }

    private fun isReusableHomeArtistHit(hit: ArtistHit, expectedIdentity: String): Boolean {
        return hit.thumbnailUrl.isNotBlank() &&
            hit.officialArtwork &&
            artistIdentityKey(hit.name) == expectedIdentity &&
            isArtistShelfNameEligible(hit.name)
    }

    private suspend fun prepareHomeArtistResolution(
        languageCode: String,
        visibleArtists: List<ArtistHit>,
        freezeVisibleShelf: Boolean,
        startupPlan: HomeStartupWorkPlan
    ) {
        if (freezeVisibleShelf) {
            awaitHomeUiIdle(startupPlan)
            return
        }

        _state.update { current ->
            if (current.languageCode == languageCode) {
                current.copy(
                    homeArtists = visibleArtists,
                    homeArtistsLoading = visibleArtists.isEmpty()
                )
            } else {
                current
            }
        }
        delay(
            if (visibleArtists.isEmpty()) {
                HOME_ARTIST_STARTUP_GRACE_MS
            } else {
                maxOf(HOME_ARTIST_STARTUP_GRACE_MS, startupPlan.artistStartDelayMs)
            }
        )
        awaitHomeUiIdle(startupPlan)
    }

    private suspend fun resolveHomeArtistShelf(
        plan: HomeArtistPlan,
        visibleArtists: List<ArtistHit>,
        fingerprint: String,
        freezeVisibleShelf: Boolean
    ): LinkedHashMap<String, ArtistHit> {
        val visibleByBrowseId = visibleArtists.associateBy { it.browseId.lowercase() }
        val visibleByIdentity = visibleArtists.associateBy { artistIdentityKey(it.name) }
        val resolved = LinkedHashMap<String, ArtistHit>()
        val semaphore = Semaphore(HOME_ARTIST_RESOLUTION_CONCURRENCY)

        withTimeoutOrNull(HOME_ARTIST_TOTAL_TIMEOUT_MS) {
            for (batch in plan.orderedCandidates.chunked(HOME_ARTIST_RESOLUTION_CONCURRENCY)) {
                val hits = coroutineScope {
                    batch.map { candidate ->
                        async {
                            resolveHomeArtistHit(
                                candidate = candidate,
                                visibleByBrowseId = visibleByBrowseId,
                                visibleByIdentity = visibleByIdentity,
                                semaphore = semaphore
                            )
                        }
                    }.awaitAll()
                }
                hits.filterNotNull()
                    .filter { hit ->
                        isTrustedHomeArtistHit(
                            hit = hit,
                            trustedArtistKeys = plan.trustedArtistKeys,
                            blockedArtistKeys = plan.blockedArtistKeys
                        )
                    }
                    .forEach { hit ->
                        resolved.putIfAbsent(hit.browseId.lowercase(), hit)
                    }

                publishPartialHomeArtists(
                    languageCode = plan.languageCode,
                    visibleArtists = visibleArtists,
                    resolved = resolved,
                    fingerprint = fingerprint,
                    freezeVisibleShelf = freezeVisibleShelf
                )
                if (resolved.size >= HOME_ARTIST_SHELF_SIZE) break
            }
        }

        visibleArtists.forEach { hit ->
            if (resolved.size < HOME_ARTIST_SHELF_SIZE) {
                resolved.putIfAbsent(hit.browseId.lowercase(), hit)
            }
        }
        return resolved
    }

    private suspend fun resolveHomeArtistHit(
        candidate: HomeArtistCandidate,
        visibleByBrowseId: Map<String, ArtistHit>,
        visibleByIdentity: Map<String, ArtistHit>,
        semaphore: Semaphore
    ): ArtistHit? {
        val identity = artistIdentityKey(candidate.name)
        val cached = candidate.browseId
            .takeIf { it.isNotBlank() }
            ?.let { visibleByBrowseId[it.lowercase()] }
            ?: visibleByIdentity[identity]
        cached?.takeIf { hit -> isReusableHomeArtistHit(hit, identity) }?.let { return it }

        return semaphore.withPermit {
            withTimeoutOrNull(HOME_ARTIST_FAST_TIMEOUT_MS) {
                runCatching {
                    if (candidate.browseId.isNotBlank()) {
                        artistRepository.artistHit(candidate.browseId, candidate.name)
                    } else {
                        artistRepository.artistHitFor(candidate.name)
                    }
                }.getOrNull()
            }
        }
    }

    private fun publishPartialHomeArtists(
        languageCode: String,
        visibleArtists: List<ArtistHit>,
        resolved: LinkedHashMap<String, ArtistHit>,
        fingerprint: String,
        freezeVisibleShelf: Boolean
    ) {
        if (freezeVisibleShelf || resolved.isEmpty() || homeArtistsFingerprint != fingerprint) return
        val partialArtists = (resolved.values + visibleArtists)
            .distinctBy { it.browseId.lowercase() }
            .take(HOME_ARTIST_SHELF_SIZE)
        _state.update { current ->
            if (current.languageCode == languageCode) {
                current.copy(homeArtists = partialArtists)
            } else {
                current
            }
        }
    }

    private fun finishFrozenHomeArtistRefresh(
        languageCode: String,
        finalArtists: List<ArtistHit>
    ) {
        if (finalArtists.size >= HOME_ARTIST_SHELF_SIZE) {
            deferredHomeArtistsSnapshot.set(finalArtists)
            scheduleDeferredHomeSnapshotApply()
            persistHomeSnapshotSync(languageCode)
        }
        _state.update { current ->
            if (current.languageCode == languageCode) {
                current.copy(homeArtistsLoading = false)
            } else {
                current
            }
        }
    }

    private fun loadReleaseRadar(deferUntilHomeIdle: Boolean = false) {
        radarJob?.cancel()
        val followed = _state.value.followedArtists
        if (followed.isEmpty()) {
            _state.update { it.copy(releaseRadar = emptyList(), similarArtists = emptyList()) }
            return
        }
        radarJob = viewModelScope.launch {
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val entries = mutableListOf<ReleaseRadarEntry>()
            val similar = LinkedHashMap<String, com.yasuda.derbis.domain.ArtistHit>()
            val startupPlan = homeStartupWorkPlan()
            val artistLimit = if (deferUntilHomeIdle) startupPlan.releaseRadarArtistCount else 8
            val releaseLimit = if (deferUntilHomeIdle) startupPlan.releasesPerArtist else 8
            followed.take(artistLimit).forEach { artist ->
                if (deferUntilHomeIdle) awaitHomeUiIdle(startupPlan)
                val profile = runCatching { artistRepository.profile(artist.browseId, artist.name) }.getOrNull() ?: return@forEach
                if (!isActive) return@launch
                (profile.albums + profile.singles).take(releaseLimit).forEach { release ->
                    val year = release.year.toIntOrNull()
                    entries += ReleaseRadarEntry(
                        artistName = profile.name,
                        artistBrowseId = profile.browseId,
                        release = release,
                        isFresh = year != null && year >= currentYear - 1
                    )
                }
                profile.relatedArtists.forEach { hit ->
                    val key = hit.name.trim().lowercase()
                    if (key !in _state.value.followedArtistKeys && !similar.containsKey(key)) {
                        similar[key] = hit
                    }
                }
            }
            if (deferUntilHomeIdle) awaitHomeUiIdle()
            val sorted = entries
                .distinctBy { it.release.browseId.ifBlank { "${it.artistName}|${it.release.title}" } }
                .sortedByDescending { it.release.year.toIntOrNull() ?: 0 }
                .take(20)
            val similarArtists = similar.values.take(12).toList()
            _state.update { current ->
                val nextRadar = sorted.ifEmpty { current.releaseRadar }
                val nextSimilarArtists = similarArtists.ifEmpty { current.similarArtists }
                if (current.releaseRadar == nextRadar && current.similarArtists == nextSimilarArtists) current
                else current.copy(releaseRadar = nextRadar, similarArtists = nextSimilarArtists)
            }
        }
    }

    fun playDailyFlow() {
        val snapshot = _state.value
        val pool = (snapshot.favorites + snapshot.recentSearches + snapshot.tracks)
            .filter { it.id.isNotBlank() }
            .distinctBy { it.id }
        if (pool.isEmpty()) return
        val seed = System.currentTimeMillis() / 86_400_000L
        val flow = pool.shuffled(kotlin.random.Random(seed)).take(30)
        playFrom(flow, flow.first(), loopOnCompletion = true)
    }

    fun setThemePreset(value: String) {
        val normalized = DerbisThemes.normalize(value)
        preferences.setThemePreset(normalized)
        _state.update { it.copy(themePreset = normalized) }
    }

    fun setThemeAccent(value: Int) {
        if (_state.value.themeAccent == value) return
        preferences.setThemeAccent(value)
        _state.update { it.copy(themeAccent = value) }
    }

    fun saveCustomTheme(theme: DerbisCustomTheme, apply: Boolean) {
        updateCustomThemes(DerbisCustomThemes.upsert(_customThemes.value, theme))
        if (apply) setThemePreset(theme.id)
    }

    fun duplicateCustomTheme(id: String, suffix: String) {
        updateCustomThemes(DerbisCustomThemes.duplicate(_customThemes.value, id, suffix))
    }

    fun deleteCustomTheme(id: String) {
        updateCustomThemes(DerbisCustomThemes.remove(_customThemes.value, id))
        if (_state.value.themePreset == id) setThemePreset(DerbisThemes.defaultPresetId)
    }

    fun restoreDefaultTheme() {
        setThemeAccent(0)
        setThemePreset(DerbisThemes.defaultPresetId)
    }

    private fun updateCustomThemes(themes: List<DerbisCustomTheme>) {
        val normalized = DerbisCustomThemes.normalized(themes)
        if (normalized == _customThemes.value) return
        DerbisThemes.setCustomThemes(normalized)
        _customThemes.value = normalized
        preferences.setCustomThemes(normalized)
    }

    fun openThemeStudio() {
        _state.update { it.copy(showThemeStudio = true) }
    }

    fun closeThemeStudio() {
        _state.update { it.copy(showThemeStudio = false) }
    }

    fun openLyricsStudio() {
        _state.update { it.copy(showLyricsStudio = true) }
    }

    fun closeLyricsStudio() {
        _state.update { it.copy(showLyricsStudio = false) }
    }

    fun setLyricsStudioSettings(settings: DerbisLyricsStudioSettings) {
        val normalized = settings.normalized()
        val generation = ++lyricsStudioMutationGeneration
        pendingLyricsStudioWrites += 1
        _state.update { it.copy(lyricsStudioSettings = normalized) }
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                val saved = preferences.setLyricsStudioSettings(normalized)
                if (generation == lyricsStudioMutationGeneration) {
                    val resolved = if (saved) normalized else preferences.lyricsStudioSettings()
                    _state.update { it.copy(lyricsStudioSettings = resolved) }
                }
            } finally {
                pendingLyricsStudioWrites -= 1
            }
        }
    }

    fun resetLyricsStudioSettings() {
        setLyricsStudioSettings(DerbisLyricsStudioSettings())
    }

    fun openHomeStudio() {
        _state.update { it.copy(showHomeStudio = true) }
    }

    fun closeHomeStudio() {
        _state.update { it.copy(showHomeStudio = false) }
    }

    fun setHomeStudioSettings(settings: DerbisHomeStudioSettings) {
        val normalized = settings.normalized()
        if (normalized == _state.value.homeStudioSettings) return
        val generation = ++homeStudioMutationGeneration
        pendingHomeStudioWrites += 1
        _state.update { it.copy(homeStudioSettings = normalized) }
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                val saved = preferences.setHomeStudioSettings(normalized)
                if (generation == homeStudioMutationGeneration) {
                    val resolved = if (saved) normalized else preferences.homeStudioSettings()
                    _state.update { it.copy(homeStudioSettings = resolved) }
                }
            } finally {
                pendingHomeStudioWrites -= 1
            }
        }
    }

    fun openMiniPlayerStudio() {
        _miniPlayerStudio.update { it.copy(visible = true) }
    }

    fun closeMiniPlayerStudio() {
        _miniPlayerStudio.update { it.copy(visible = false) }
    }

    fun setMiniPlayerStudioSettings(settings: DerbisMiniPlayerStudioSettings) {
        val normalized = settings.normalized()
        val previous = _miniPlayerStudio.value.settings
        if (normalized == previous) return
        val generation = ++miniPlayerStudioMutationGeneration
        pendingMiniPlayerStudioWrites += 1
        _miniPlayerStudio.update { it.copy(settings = normalized) }
        val navigation = _navigationStudio.value.settings
        val pairedNav = DerbisYtMusicPairing.navStyleFor(previous.style, normalized.style, navigation.style)
        if (pairedNav != navigation.style) setNavigationStudioSettings(navigation.withStyle(pairedNav))
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                val saved = preferences.setMiniPlayerStudioSettings(normalized)
                if (generation == miniPlayerStudioMutationGeneration) {
                    val resolved = if (saved) normalized else preferences.miniPlayerStudioSettings()
                    _miniPlayerStudio.update { it.copy(settings = resolved) }
                }
            } finally {
                pendingMiniPlayerStudioWrites -= 1
            }
        }
    }

    fun openNavigationStudio() {
        _navigationStudio.update { it.copy(visible = true) }
    }

    fun closeNavigationStudio() {
        _navigationStudio.update { it.copy(visible = false) }
    }

    fun openTabBarEditor() {
        _tabBarEditor.update { it.copy(visible = true) }
    }

    fun closeTabBarEditor() {
        _tabBarEditor.update { it.copy(visible = false) }
    }

    fun requestLibrarySection(section: String) {
        _librarySectionRequest.value = section to System.currentTimeMillis()
    }

    fun setTabBarConfig(config: DerbisTabBarConfig) {
        val normalized = config.normalized()
        val previous = _tabBarEditor.value.config
        if (normalized == previous) return
        val generation = ++tabBarConfigMutationGeneration
        pendingTabBarConfigWrites += 1
        _tabBarEditor.update { it.copy(config = normalized) }
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                val saved = preferences.setTabBarConfig(normalized)
                if (generation == tabBarConfigMutationGeneration) {
                    val resolved = if (saved) normalized else preferences.tabBarConfig()
                    _tabBarEditor.update { it.copy(config = resolved) }
                }
            } finally {
                pendingTabBarConfigWrites -= 1
            }
        }
    }

    fun setNavigationStudioSettings(settings: DerbisNavigationStudioSettings) {
        val normalized = settings.normalized()
        val previous = _navigationStudio.value.settings
        if (normalized == previous) return
        val generation = ++navigationStudioMutationGeneration
        pendingNavigationStudioWrites += 1
        _navigationStudio.update { it.copy(settings = normalized) }
        val miniPlayer = _miniPlayerStudio.value.settings
        val pairedMini = DerbisYtMusicPairing.miniStyleFor(previous.style, normalized.style, miniPlayer.style)
        if (pairedMini != miniPlayer.style) setMiniPlayerStudioSettings(miniPlayer.withStyle(pairedMini))
        viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                val saved = preferences.setNavigationStudioSettings(normalized)
                if (generation == navigationStudioMutationGeneration) {
                    val resolved = if (saved) normalized else preferences.navigationStudioSettings()
                    _navigationStudio.update { it.copy(settings = resolved) }
                }
            } finally {
                pendingNavigationStudioWrites -= 1
            }
        }
    }

    private fun widgetAccentColor(track: Track?): Int {
        if (track == null) return WIDGET_DEFAULT_ACCENT
        val cached = ArtworkPaletteCache.peek(
            ArtworkPaletteCache.key(
                trackId = track.id,
                thumbnailUrl = track.thumbnailUrl,
                largeThumbnailUrl = track.largeThumbnailUrl
            )
        )
        val start = cached?.start ?: track.accentStart
        return if (start == 0) WIDGET_DEFAULT_ACCENT else start
    }
    private fun updateWidget() {
        val snapshot = _state.value
        val track = snapshot.currentTrack
        DerbisWidgetCenter.update(
            getApplication<Application>().applicationContext,
            track?.title,
            track?.artist,
            track?.largeThumbnailUrl?.ifBlank { track.thumbnailUrl },
            snapshot.isPlaying,
            widgetAccentColor(track)
        )
    }


    private fun loadPlaylists() {
        viewModelScope.launch {
            val lists = playlistStore.loadAll()
            val tags = playlistStore.allTags()
            _state.update { it.copy(playlists = lists, playlistTags = tags) }
        }
    }

    private fun loadExcludedArtists() {
        val loadGeneration = excludedArtistsGeneration
        viewModelScope.launch {
            val excluded = excludedArtistsStore.load()
            if (loadGeneration != excludedArtistsGeneration) return@launch
            applyExcludedArtists(excluded)
        }
    }

    private fun loadRecommendationFeedback() {
        viewModelScope.launch {
            recommendationFeedbackMutationMutex.withLock {
                applyRecommendationFeedback(recommendationFeedbackStore.load())
            }
        }
    }

    private fun applyRecommendationFeedback(feedback: RecommendationFeedback) {
        if (_state.value.recommendationFeedback == feedback) return
        _state.update { it.copy(recommendationFeedback = feedback) }
    }

    fun setTrackFeedback(track: Track, kind: RecommendationFeedbackKind) {
        val entry = RecommendationFeedback.entryFor(track, kind) ?: return
        viewModelScope.launch {
            recommendationFeedbackMutationMutex.withLock {
                val current = _state.value.recommendationFeedback.kindFor(track)
                val updated = if (current == kind) {
                    recommendationFeedbackStore.clear(entry.trackKey)
                } else {
                    recommendationFeedbackStore.record(entry)
                }
                applyRecommendationFeedback(updated)
            }
        }
    }

    private fun loadAmbientSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            val settings = preferences.ambientSettings()
            withContext(Dispatchers.Main) {
                _state.update { it.copy(ambientSettings = settings) }
            }
        }
    }

    private fun applyExcludedArtists(excluded: List<ExcludedArtist>) {
        _state.update {
            it.copy(
                excludedArtists = excluded,
                artistExclusions = ArtistExclusions.from(excluded)
            )
        }
    }

    fun toggleExcludeArtist(browseId: String, name: String) {
        val cleanName = name.trim()
        if (!isExcludableArtist(browseId, cleanName)) return
        val key = excludedArtistKeyOf(browseId, cleanName)
        val current = _state.value.excludedArtists
        val alreadyExcluded = current.any { it.key == key }
        val updated = if (alreadyExcluded) {
            current.filterNot { it.key == key }
        } else {
            listOf(ExcludedArtist(browseId.trim(), cleanName, System.currentTimeMillis())) +
                current.filterNot { it.key == key }
        }
        applyExcludedArtists(updated)
        excludedArtistsGeneration++
        val mutationGeneration = excludedArtistsGeneration
        viewModelScope.launch {
            if (alreadyExcluded) {
                excludedArtistsStore.include(browseId, cleanName)
            } else {
                excludedArtistsStore.exclude(browseId, cleanName)
            }
            val reloaded = excludedArtistsStore.load()
            if (mutationGeneration != excludedArtistsGeneration) return@launch
            applyExcludedArtists(reloaded)
        }
    }

    fun includeArtist(artist: ExcludedArtist) {
        val remaining = _state.value.excludedArtists.filterNot { it.key == artist.key }
        applyExcludedArtists(remaining)
        excludedArtistsGeneration++
        val mutationGeneration = excludedArtistsGeneration
        viewModelScope.launch {
            excludedArtistsStore.include(artist.browseId, artist.name)
            val reloaded = excludedArtistsStore.load()
            if (mutationGeneration != excludedArtistsGeneration) return@launch
            applyExcludedArtists(reloaded)
        }
    }

    fun setPlaylistHidden(playlistId: String, hidden: Boolean) {
        if (playlistId.isBlank()) return
        viewModelScope.launch {
            playlistStore.setHidden(playlistId, hidden)
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
        }
    }

    fun createPlaylistTag(name: String, assignToPlaylistId: String? = null) {
        if (!isValidPlaylistTagName(name)) return
        viewModelScope.launch {
            val tag = playlistStore.createTag(name) ?: return@launch
            if (!assignToPlaylistId.isNullOrBlank()) {
                val existing = playlistStore.load(assignToPlaylistId)?.tags?.map { it.id }.orEmpty()
                if (tag.id !in existing) {
                    playlistStore.setPlaylistTags(assignToPlaylistId, existing + tag.id)
                }
            }
            loadPlaylists()
            assignToPlaylistId?.let { refreshOpenPlaylist(it) }
        }
    }

    fun renamePlaylistTag(tagId: String, name: String) {
        if (tagId.isBlank() || !isValidPlaylistTagName(name)) return
        viewModelScope.launch {
            playlistStore.renameTag(tagId, name)
            loadPlaylists()
            _state.value.openPlaylist?.id?.let { refreshOpenPlaylist(it) }
        }
    }

    fun deletePlaylistTag(tagId: String) {
        if (tagId.isBlank()) return
        viewModelScope.launch {
            playlistStore.deleteTag(tagId)
            loadPlaylists()
            _state.value.openPlaylist?.id?.let { refreshOpenPlaylist(it) }
        }
    }

    fun setPlaylistTags(playlistId: String, tagIds: List<String>) {
        if (playlistId.isBlank()) return
        viewModelScope.launch {
            playlistStore.setPlaylistTags(playlistId, tagIds)
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
        }
    }

    fun openAmbient() {
        if (_state.value.showAmbient) return
        _state.update { it.copy(showAmbient = true) }
    }

    fun closeAmbient() {
        if (!_state.value.showAmbient) return
        _state.update { it.copy(showAmbient = false) }
    }

    fun updateAmbientSettings(settings: DerbisAmbientSettings) {
        val normalized = settings.normalized()
        _state.update { it.copy(ambientSettings = normalized) }
        viewModelScope.launch(Dispatchers.IO) { preferences.setAmbientSettings(normalized) }
    }

    private fun refreshForgottenFavorites() {
        forgottenFavoritesJob?.cancel()
        val favorites = _state.value.favorites
        if (favorites.isEmpty()) {
            if (_state.value.forgottenFavorites.isNotEmpty()) {
                _state.update { it.copy(forgottenFavorites = emptyList()) }
            }
            return
        }
        forgottenFavoritesJob = viewModelScope.launch(Dispatchers.Default) {
            val keys = ForgottenFavorites.listeningKeys(favorites)
            val lastPlayed = listeningPulseStore.lastPlayedByKey(keys)
            val selected = ForgottenFavorites.select(favorites, lastPlayed)
            withContext(Dispatchers.Main) {
                if (_state.value.favorites !== favorites) return@withContext
                if (_state.value.forgottenFavorites != selected) {
                    _state.update { it.copy(forgottenFavorites = selected) }
                }
            }
        }
    }

    fun createPlaylist(name: String, firstTrack: Track? = null) {
        viewModelScope.launch {
            playlistStore.create(name, firstTrack)
            loadPlaylists()
        }
    }

    fun refreshYoutubeMusicImports() {
        loadPlaylists()
    }

    fun createPlaylistWithTracks(name: String, tracks: List<Track>) {
        viewModelScope.launch {
            val cleanTracks = tracks.distinctBy { it.id }.filter { it.id.isNotBlank() }
            if (cleanTracks.isEmpty()) {
                _state.update { it.copy(offlineExportMessage = DerbisStrings.forCode(it.languageCode).queueEmpty) }
                return@launch
            }
            val playlist = runCatchingPreservingCancellation {
                playlistStore.createWithTracks(name, cleanTracks.map { it.copy(streamUrl = "") })
            }.onFailure { error ->
                Timber.w(error, "Playlist batch create failed")
            }.getOrNull()
            if (playlist == null) {
                _state.update {
                    it.copy(offlineExportMessage = DerbisStrings.forCode(it.languageCode).mixLabSaveFailed)
                }
                return@launch
            }
            loadPlaylists()
            _state.update {
                it.copy(offlineExportMessage = DerbisStrings.forCode(it.languageCode).mixLabSaveSuccess)
            }
        }
    }

    fun openPlaylistImport(prefill: String? = null) = playlistImport.open(prefill)

    fun importPlaylistFile(uri: android.net.Uri) {
        viewModelScope.launch {
            val appContext = getApplication<Application>().applicationContext
            val (text, name, failure) = withContext(Dispatchers.IO) { readImportDocument(appContext, uri) }
            playlistImport.loadFile(text, name, failure)
        }
    }

    fun replacePlaylistTrack(playlistId: String, oldTrackId: String, replacement: Track) {
        viewModelScope.launch {
            val replaced = playlistStore.replaceTrack(playlistId, oldTrackId, replacement)
            if (replaced) {
                loadPlaylists()
                refreshOpenPlaylist(playlistId)
            } else {
                _state.update { current ->
                    current.copy(offlineExportMessage = playlistImportHubCopy(current.languageCode).changeMatchConflict)
                }
            }
        }
    }

    fun searchPlaylistReplacements(
        reference: Track,
        query: String,
        origin: com.yasuda.derbis.nexus.playlistimport.CandidateOrigin,
        onResult: (List<Pair<com.yasuda.derbis.nexus.playlistimport.MatchEvaluation, Track>>) -> Unit
    ) {
        replacementSearchJob?.cancel()
        replacementSearchJob = viewModelScope.launch {
            val identity = reference.toImportIdentity(0)
            val results = withContext(Dispatchers.IO) {
                playlistImportCatalog.search(query, origin)
                    .filter { it.candidate.id != reference.id }
                    .map { com.yasuda.derbis.nexus.playlistimport.PlaylistMatchEngine.evaluate(identity, it.candidate) to it.track }
                    .sortedByDescending { it.first.score }
            }
            onResult(results)
        }
    }

    private fun readImportDocument(
        context: android.content.Context,
        uri: android.net.Uri
    ): Triple<String?, String, PlaylistImportFailureKind> {
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "playlist"
        val read = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                com.yasuda.derbis.data.readUtf8Bounded(stream, MAX_IMPORT_FILE_BYTES)
            }
        }.onFailure { Timber.w(it, "Unable to read playlist import file") }
        val failure = if (read.isSuccess) PlaylistImportFailureKind.TOO_LARGE else PlaylistImportFailureKind.FILE_MALFORMED
        return Triple(read.getOrNull(), name, failure)
    }

    fun playlistShareLink(playlist: com.yasuda.derbis.domain.Playlist): String? =
        DerbisPlaylistShareCodec.encodeLink(
            title = playlist.name,
            tracks = playlist.tracks.map { track ->
                DerbisSharedTrack(id = track.id, title = track.title, artist = track.artist)
            }
        )

    fun importSharedPlaylist() {
        val preview = _state.value.sharedMediaPreview ?: return
        if (preview.request.kind != SharedMediaKind.DerbisPlaylist) return
        val payload = preview.request.sharedPlaylistPayload
        dismissSharedMedia()
        playlistImport.open("derbis://playlist?v=${DerbisPlaylistShareCodec.SCHEMA_VERSION}&d=$payload")
    }

    private fun enhanceVideoSection(
        videos: List<Track>,
        languageCode: String,
        requestGeneration: Long,
        publish: (List<Track>) -> Unit
    ) {
        if (!_state.value.interfaceSettings.enhanceVideoMetadata) {
            videoMetadataJob?.cancel()
            videoMetadataJob = null
            return
        }
        val candidates = videos.filter { DEARROW_VIDEO_ID_PATTERN.matches(it.id) }.take(MAX_DEARROW_VIDEOS)
        if (candidates.isEmpty()) return
        videoMetadataJob?.cancel()
        videoMetadataJob = viewModelScope.launch(Dispatchers.IO) {
            val limiter = kotlinx.coroutines.sync.Semaphore(DEARROW_CONCURRENCY)
            val enhanced = candidates.map { track ->
                async {
                    limiter.withPermit {
                        val original = VideoMetadata(
                            videoId = track.id,
                            title = track.title,
                            thumbnailUrl = track.largeThumbnailUrl.ifBlank { track.thumbnailUrl }
                        )
                        val updated = runCatchingPreservingCancellation {
                            videoMetadataEnhancer.enhance(original)
                        }.getOrDefault(original)
                        if (updated == original) null else track.id to updated
                    }
                }
            }.awaitAll().filterNotNull().toMap()
            if (enhanced.isEmpty() || !isActive) return@launch
            withContext(Dispatchers.Main.immediate) {
                val current = _state.value
                if (
                    !isActive ||
                    musicVideosRequestGeneration != requestGeneration ||
                    current.languageCode != languageCode ||
                    !current.interfaceSettings.enhanceVideoMetadata
                ) {
                    return@withContext
                }
                publish(
                    videos.map { track ->
                        val update = enhanced[track.id] ?: return@map track
                        track.copy(
                            title = update.title,
                            thumbnailUrl = update.thumbnailUrl.ifBlank { track.thumbnailUrl },
                            largeThumbnailUrl = update.thumbnailUrl.ifBlank { track.largeThumbnailUrl }
                        )
                    }
                )
            }
        }
    }

    fun startMusicRecognition() {
        ensureRecognitionCollector()
        _state.update { it.copy(showRecognition = true, recognitionMatch = null) }
        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            derbisContext,
            android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            _state.update { it.copy(recognitionState = RecognitionState.Error(RecognitionErrorKind.PermissionDenied)) }
            return
        }
        runCatching {
            androidx.core.content.ContextCompat.startForegroundService(
                derbisContext,
                MusicRecognitionService.microphoneIntent(derbisContext)
            )
        }.onFailure { Timber.w(it, "Microphone recognition service could not start") }
    }

    fun startDeviceRecognition() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        ensureRecognitionCollector()
        _state.update { it.copy(showRecognition = true, recognitionMatch = null) }
        runCatching { derbisContext.startActivity(RecognitionProjectionActivity.intent(derbisContext)) }
            .onFailure { Timber.w(it, "Device playback recognition could not start") }
    }

    fun openRecognition() {
        ensureRecognitionCollector()
        _state.update { it.copy(showRecognition = true) }
    }

    fun closeRecognition() {
        _state.update { it.copy(showRecognition = false) }
    }

    fun deleteRecognitionEntry(id: String) {
        viewModelScope.launch { DerbisRecognitionCenter.history(derbisContext).delete(id) }
    }

    fun clearRecognitionHistory() {
        viewModelScope.launch { DerbisRecognitionCenter.history(derbisContext).clear() }
    }

    fun openRecognitionResult(entry: RecognitionHistoryEntry) {
        _state.update {
            it.copy(
                showRecognition = true,
                recognitionState = RecognitionState.Result(entry.result),
                recognitionMatch = null
            )
        }
        matchRecognitionResult(entry.result)
    }

    fun playRecognitionMatch() {
        val track = _state.value.recognitionMatch ?: return
        _state.update { it.copy(showRecognition = false) }
        play(track)
    }

    fun searchRecognitionResult(result: RecognitionResult) {
        val query = RecognitionSearchQuery.from(result)
        if (query.isBlank()) return
        _state.update { it.copy(showRecognition = false) }
        setQuery(query)
        searchNow(query)
    }

    private fun ensureRecognitionCollector() {
        if (recognitionCollectorJob != null) return
        recognitionCollectorJob = viewModelScope.launch {
            recognitionController.state.collect { recognitionState ->
                _state.update { it.copy(recognitionState = recognitionState) }
                if (recognitionState is RecognitionState.Result) {
                    matchRecognitionResult(recognitionState.result)
                }
            }
        }
    }

    private fun observeFavoriteStore() {
        favoriteStoreJob?.cancel()
        favoriteStoreJob = viewModelScope.launch {
            favoritesStore.observeMembership().collect { membership ->
                val addedCurrent = favoriteMutationMutex.withLock {
                    val previous = _state.value.favorites
                    val stale = withContext(Dispatchers.Default) { !membership.sameTracksAs(previous) }
                    if (!stale) return@withLock null
                    val favorites = withContext(Dispatchers.IO) { favoritesStore.load() }
                    val timestamps = favoritesStore.loadTimestampsSuspending()
                    _state.update { state ->
                        state.copy(
                            favorites = favorites,
                            favoriteIds = favorites.map { favorite -> favorite.id }.toSet(),
                            favoriteTimestamps = timestamps
                        )
                    }
                    withContext(Dispatchers.Default) {
                        val current = _state.value.currentTrack
                            ?.let { track -> FavoriteMembership.of(listOf(track)) }
                        val previousMembership = FavoriteMembership.of(previous)
                        favorites.filter { track ->
                            current?.contains(track) == true && !previousMembership.contains(track)
                        }
                    }
                } ?: return@collect
                refreshForgottenFavorites()
                addedCurrent.forEach { track -> autoDownloadFavorite(track, becameFavorite = true) }
            }
        }
    }

    private fun observeRecognitionHistory() {
        recognitionHistoryJob?.cancel()
        recognitionHistoryJob = viewModelScope.launch {
            DerbisRecognitionCenter.observeHistory(derbisContext).collect { entries ->
                _state.update { it.copy(recognitionHistory = entries) }
            }
        }
    }

    private fun matchRecognitionResult(result: RecognitionResult) {
        recognitionMatchJob?.cancel()
        _state.update { it.copy(recognitionMatching = true, recognitionMatch = null) }
        recognitionMatchJob = viewModelScope.launch(Dispatchers.IO) {
            val match = runCatching {
                recognitionCatalogMatcher.match(result, _state.value.languageCode)
            }.getOrNull()
            _state.update { it.copy(recognitionMatching = false, recognitionMatch = match) }
        }
    }

    private fun resetRecognitionCollector() {
        recognitionCollectorJob?.cancel()
        recognitionCollectorJob = null
        recognitionMatchJob?.cancel()
        recognitionMatchJob = null
        _state.update {
            it.copy(
                recognitionState = RecognitionState.Idle,
                recognitionMatch = null,
                recognitionMatching = false
            )
        }
    }

    fun cancelMusicRecognition() {
        recognitionController.cancel()
        recognitionMatchJob?.cancel()
        recognitionMatchJob = null
        _state.update {
            it.copy(
                recognitionState = RecognitionState.Idle,
                recognitionMatch = null,
                recognitionMatching = false
            )
        }
    }

    fun openJam() {
        _state.update { it.copy(showJam = true) }
    }

    fun closeJam() {
        _state.update { it.copy(showJam = false) }
    }

    fun setJamDisplayName(value: String) {
        val trimmed = value.take(JAM_DISPLAY_NAME_MAX_LENGTH)
        _state.update { it.copy(jamDisplayName = trimmed) }
        viewModelScope.launch(Dispatchers.IO) { preferences.setJamDisplayName(trimmed) }
    }

    fun createJam(
        transportMode: JamTransportMode,
        permission: JamGuestPermission,
        approvalRequired: Boolean = true
    ) {
        viewModelScope.launch {
            jamController.createJam(
                displayName = jamDisplayNameOrDefault(),
                guestPermission = permission,
                approvalRequired = approvalRequired,
                transportMode = transportMode
            )
        }
    }

    fun joinJam(code: String) {
        viewModelScope.launch {
            val identity = withContext(Dispatchers.IO) { preferences.jamGuestId() }
            jamController.joinJam(code, jamDisplayNameOrDefault(), identity)
        }
    }

    fun leaveJam() {
        viewModelScope.launch { jamController.leave() }
    }

    fun endJam() {
        viewModelScope.launch { jamController.endJam() }
    }

    fun setJamPermission(permission: JamGuestPermission) {
        viewModelScope.launch { jamController.setGuestPermission(permission) }
    }

    fun removeJamParticipant(participantId: String, ban: Boolean = false) {
        viewModelScope.launch { jamController.removeParticipant(participantId, ban) }
    }

    fun approveJamParticipant(participantId: String) {
        viewModelScope.launch { jamController.approveParticipant(participantId) }
    }

    fun rejectJamParticipant(participantId: String) {
        viewModelScope.launch { jamController.rejectParticipant(participantId) }
    }

    fun setJamSessionLocked(locked: Boolean) {
        viewModelScope.launch { jamController.setSessionLocked(locked) }
    }

    fun setJamApprovalRequired(required: Boolean) {
        viewModelScope.launch { jamController.setApprovalRequired(required) }
    }

    fun clearJamBans() {
        viewModelScope.launch { jamController.clearBans() }
    }

    fun clearJamFailure() = jamController.clearFailure()

    private fun jamDisplayNameOrDefault(): String {
        val name = _state.value.jamDisplayName.trim()
        return name.ifBlank { _state.value.userName.trim().ifBlank { "Derbis" } }
    }

    private fun observeJamState() {
        jamStateJob?.cancel()
        jamStateJob = viewModelScope.launch {
            jamController.state.collect { jam -> _state.update { it.copy(jam = jam) } }
        }
    }

    private fun jamPlaybackSnapshot(): JamPlaybackSnapshot {
        val current = _state.value
        return JamPlaybackSnapshot(
            queue = current.queue.take(JamSessionState.MAX_QUEUE_SIZE).map(::toJamTrack),
            currentIndex = current.queueCurrentIndex,
            currentMediaId = current.currentTrack?.id.orEmpty(),
            positionMs = player.positionMs.coerceAtLeast(0L),
            playWhenReady = current.isPlaying,
            shuffle = current.shuffleEnabled,
            repeatMode = current.repeatMode.ordinal
        )
    }

    private fun applyJamAction(action: JamAction) {
        when (action) {
            is JamAction.AddTrack -> addToQueueLocal(fromJamTrack(action.track))
            is JamAction.AddTracks -> {
                val tracks = action.tracks.map(::fromJamTrack)
                queueEngine.addLast(tracks)
                refreshQueuePrefetch()
                val strings = DerbisStrings.forCode(_state.value.languageCode)
                _state.update {
                    it.copy(offlineExportMessage = "${strings.addToQueue}: ${strings.formatTrackCount(tracks.size)}")
                }
            }
            is JamAction.PlayNextTracks -> {
                val tracks = action.tracks.map(::fromJamTrack)
                queueEngine.playNext(tracks)
                refreshQueuePrefetch()
                val strings = DerbisStrings.forCode(_state.value.languageCode)
                _state.update {
                    val message = if (tracks.size == 1) {
                        "${strings.playNext}: ${tracks.first().title}"
                    } else {
                        "${strings.playNext}: ${strings.formatTrackCount(tracks.size)}"
                    }
                    it.copy(offlineExportMessage = message)
                }
            }
            is JamAction.RemoveTrack -> {
                val index = _state.value.queue.indexOfFirst { it.id == action.trackId }
                if (index >= 0) removeFromQueueLocal(index)
            }
            is JamAction.SelectIndex -> queueEngine.select(action.index)?.let(::startResolve)
            is JamAction.SetPlayWhenReady -> if (_state.value.isPlaying != action.playWhenReady) togglePlayLocal()
            is JamAction.Seek -> seekToPositionMs(action.positionMs)
            JamAction.Next -> nextLocal()
            JamAction.Previous -> previousLocal()
        }
    }

    private fun applyJamRemoteState(state: JamSessionState) {
        if (_state.value.jam.isHost) return
        val desiredIds = state.queue.map(JamTrack::id)
        if (desiredIds.isEmpty()) {
            queueEngine.replace(emptyList(), -1, keepPlaybackModes = true, radioEnabled = false)
            closePlayer()
            return
        }
        val localIds = _state.value.queue.map(Track::id)
        val targetIndex = state.currentIndex.coerceIn(0, desiredIds.lastIndex)
        val predicted = JamPlaybackSync.predictedPositionMs(
            state = state,
            receivedAtElapsedMs = state.updatedAtElapsedMs,
            nowElapsedMs = SystemClock.elapsedRealtime()
        )
        queueEngine.setShuffle(state.shuffle)
        val repeatMode = RepeatMode.entries.getOrElse(state.repeatMode) { RepeatMode.Off }
        queueEngine.setRepeatMode(repeatMode)
        player.setRepeatOne(repeatMode == RepeatMode.One)
        if (desiredIds != localIds) {
            val tracks = state.queue.map(::fromJamTrack)
            queueEngine.replace(
                tracks,
                targetIndex,
                positionMs = predicted,
                keepPlaybackModes = true,
                radioEnabled = false
            )
            pendingSeekMs = predicted
            startResolve(tracks[targetIndex], startPaused = !state.playWhenReady)
            return
        }
        if (targetIndex != _state.value.queueCurrentIndex) {
            queueEngine.select(targetIndex, positionMs = predicted)?.let { track ->
                pendingSeekMs = predicted
                startResolve(track, startPaused = !state.playWhenReady)
            }
            return
        }
        if (_state.value.isPlaying != state.playWhenReady) togglePlayLocal()
        if (JamPlaybackSync.shouldSeek(player.positionMs, predicted, state.playWhenReady)) {
            seekToPositionMs(predicted)
        }
    }

    private fun seekToPositionMs(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        player.seekTo(target)
        queueEngine.updatePosition(target)
        _state.update { it.copy(positionMs = target) }
    }

    private fun routeJamAction(action: JamAction): Boolean {
        if (!_state.value.jam.isActive) return false
        viewModelScope.launch { jamController.requestAction(action) }
        return true
    }

    private fun toJamTrack(track: Track): JamTrack = JamTrack(
        id = track.id,
        title = track.title,
        artist = track.artist,
        durationMs = track.durationMs,
        thumbnailUrl = track.thumbnailUrl
    )

    private fun fromJamTrack(track: JamTrack): Track = Track(
        id = track.id,
        title = track.title,
        artist = track.artist,
        album = "",
        durationMs = track.durationMs,
        streamUrl = "",
        videoUrl = "",
        thumbnailUrl = track.thumbnailUrl,
        largeThumbnailUrl = track.thumbnailUrl,
        source = JAM_TRACK_SOURCE,
        moodTags = emptySet(),
        energy = 0,
        vocal = 0,
        replayScore = 0,
        cacheScore = 0,
        accentStart = 0,
        accentEnd = 0
    )

    fun updateNetworkSettings(settings: DerbisNetworkSettings, proxyPassword: String?) {
        val willHavePassword = when {
            proxyPassword == null -> _state.value.networkProxyPasswordSet
            proxyPassword.isEmpty() -> false
            else -> true
        }
        val errors = DerbisNetworkSettingsValidator.validate(settings, willHavePassword)
        if (errors.isNotEmpty()) {
            _state.update { it.copy(networkErrors = errors) }
            return
        }
        val normalized = settings.normalized()
        _state.update { it.copy(networkErrors = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) {
            DerbisNetworkController.apply(derbisContext, normalized, proxyPassword)
            val stored = networkStore.settings()
            val hasPassword = networkStore.hasProxyPassword()
            _state.update {
                it.copy(
                    networkSettings = stored,
                    networkProxyPasswordSet = hasPassword,
                    networkTestOutcome = null
                )
            }
        }
    }

    fun testNetworkConfiguration(settings: DerbisNetworkSettings, proxyPassword: String?) {
        networkTestJob?.cancel()
        _state.update { it.copy(networkTesting = true, networkTestOutcome = null) }
        networkTestJob = viewModelScope.launch {
            val resolvedProxyPassword: String =
                proxyPassword ?: withContext(Dispatchers.IO) { networkStore.proxyPassword() }
            val outcome = runCatching { DerbisNetworkTester.test(settings, resolvedProxyPassword) }
                .getOrDefault(DerbisNetworkTestOutcome.UnknownError)
            _state.update { it.copy(networkTesting = false, networkTestOutcome = outcome) }
        }
    }

    fun clearNetworkTestOutcome() {
        _state.update { it.copy(networkTestOutcome = null, networkErrors = emptyList()) }
    }

    fun renamePlaylist(playlistId: String, name: String) {
        viewModelScope.launch {
            playlistStore.rename(playlistId, name)
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
        }
    }

    fun deletePlaylist(playlistId: String) {
        SpeedDial.playlistKey(playlistId)?.let(::removeSpeedDialPin)
        viewModelScope.launch {
            playlistStore.delete(playlistId)
            _state.update { if (it.openPlaylist?.id == playlistId) it.copy(openPlaylist = null) else it }
            loadPlaylists()
        }
    }

    fun deletePlaylists(playlistIds: Collection<String>) {
        val uniqueIds = playlistIds.filter(String::isNotBlank).toSet()
        if (uniqueIds.isEmpty()) return
        val pinKeys = uniqueIds.mapNotNullTo(HashSet()) { SpeedDial.playlistKey(it) }
        if (pinKeys.isNotEmpty()) {
            mutateSpeedDial { pins -> pins.filterNot { it.key in pinKeys } }
        }
        viewModelScope.launch {
            uniqueIds.forEach { playlistStore.delete(it) }
            _state.update { current ->
                if (current.openPlaylist?.id in uniqueIds) current.copy(openPlaylist = null) else current
            }
            loadPlaylists()
            _state.update { it.copy(offlineExportMessage = "Playlist eliminate: ${uniqueIds.size}") }
        }
    }

    fun addToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            playlistStore.addTrack(playlistId, track.copy(streamUrl = ""))
            val plName = playlistStore.load(playlistId)?.name ?: "Playlist"
            com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.init(getApplication())
            com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.notifyTrackAdded(
                playlistId = playlistId,
                playlistName = plName,
                trackTitle = track.title,
                trackArtist = track.artist
            )
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
        }
    }

    fun addTracksToPlaylist(playlistId: String, tracks: List<Track>) {
        val cleanTracks = tracks.distinctBy { it.id }.filter { it.id.isNotBlank() }
        if (cleanTracks.isEmpty()) return
        viewModelScope.launch {
            val saved = runCatchingPreservingCancellation {
                playlistStore.addTracks(playlistId, cleanTracks.map { it.copy(streamUrl = "") })
            }.onFailure { error ->
                Timber.w(error, "Playlist batch add failed")
            }.isSuccess
            if (!saved) {
                _state.update {
                    it.copy(offlineExportMessage = DerbisStrings.forCode(it.languageCode).mixLabSaveFailed)
                }
                return@launch
            }
            val plName = playlistStore.load(playlistId)?.name ?: "Playlist"
            val first = cleanTracks.first()
            val label = if (cleanTracks.size == 1) first.title else "${first.title} +${cleanTracks.size - 1} more"
            com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.init(getApplication())
            com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.notifyTrackAdded(
                playlistId = playlistId,
                playlistName = plName,
                trackTitle = label,
                trackArtist = first.artist
            )
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
            _state.update {
                it.copy(offlineExportMessage = DerbisStrings.forCode(it.languageCode).mixLabSaveSuccess)
            }
        }
    }

    fun removeFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            playlistStore.removeTrack(playlistId, trackId)
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
        }
    }

    fun removeTracksFromPlaylist(playlistId: String, tracks: List<Track>) {
        val trackIds = tracks.map { it.id }.filter(String::isNotBlank).toSet()
        if (trackIds.isEmpty()) return
        viewModelScope.launch {
            playlistStore.removeTracks(playlistId, trackIds)
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
            _state.update { it.copy(offlineExportMessage = "Rimossi ${trackIds.size} brani dalla playlist") }
        }
    }

    fun reorderPlaylist(playlistId: String, orderedTracks: List<Track>) {
        viewModelScope.launch {
            playlistStore.reorder(playlistId, orderedTracks)
            loadPlaylists()
            refreshOpenPlaylist(playlistId)
            _state.update { it.copy(offlineExportMessage = "Ordine playlist salvato") }
        }
    }

    fun openPlaylist(playlistId: String) {
        playerReturnDetail = null
        viewModelScope.launch {
            val pl = playlistStore.load(playlistId)
            _state.update { it.copy(openPlaylist = pl) }
        }
    }

    fun closePlaylist() {
        _state.update { it.copy(openPlaylist = null) }
    }

    fun openPlaylistStudio(playlistId: String? = null) {
        val snapshot = _state.value
        val draft = if (playlistId == null) {
            com.yasuda.derbis.domain.PlaylistStudioEdits.startNew()
        } else {
            val playlist = snapshot.openPlaylist?.takeIf { it.id == playlistId }
                ?: snapshot.playlists.firstOrNull { it.id == playlistId }
                ?: return
            com.yasuda.derbis.domain.PlaylistStudioEdits.startFrom(playlist)
        }
        playlistStudio.open(draft) {
            listOf(
                snapshot.favorites,
                snapshot.recentListens,
                snapshot.queue,
                snapshot.playlists.flatMap { it.tracks },
                snapshot.recentSearches
            )
        }
    }

    fun closePlaylistStudio() = playlistStudio.close()

    fun openMixStudio(playlistId: String) {
        viewModelScope.launch {
            val playlist = playlistStore.load(playlistId) ?: return@launch
            mixStudio.open(playlist, mixStudioStore.load(playlistId))
        }
    }

    fun closeMixStudio() = mixStudio.close()

    fun openMixLab(initialParams: com.yasuda.derbis.domain.MixLabParams = com.yasuda.derbis.domain.MixLabParams()) {
        mixLab.open(initialParams)
    }

    fun closeMixLab() = mixLab.close()

    fun playMixLabResult(shuffled: Boolean = false) {
        val tracks = mixLab.session.value?.result?.tracks.orEmpty()
        if (tracks.isEmpty()) return
        val ordered = if (shuffled) tracks.shuffled() else tracks
        playFrom(ordered, ordered.first())
    }

    fun addMixLabResultToQueue() {
        val tracks = mixLab.session.value?.result?.tracks.orEmpty()
        if (tracks.isEmpty()) return
        addTracksToQueue(tracks)
    }

    fun playPlaylist(playlistId: String, startTrackId: String? = null) {
        viewModelScope.launch {
            val pl = playlistStore.load(playlistId) ?: return@launch
            if (pl.tracks.isEmpty()) return@launch
            val plan = mixStudioStore.load(playlistId)
            val start = startTrackId?.let { id -> pl.tracks.firstOrNull { it.id == id } } ?: pl.tracks.first()
            com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.init(getApplication())
            com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.notifyPlaybackStarted(
                playlistId = playlistId,
                playlistName = pl.name,
                trackTitle = start.title,
                trackArtist = start.artist
            )
            playFrom(
                pl.tracks,
                start,
                loopOnCompletion = true,
                mixStudioPlaylistId = playlistId.takeIf { plan?.enabled == true }
            )
        }
    }

    private suspend fun refreshOpenPlaylist(playlistId: String) {
        if (_state.value.openPlaylist?.id != playlistId) return
        val pl = playlistStore.load(playlistId)
        _state.update { it.copy(openPlaylist = pl) }
    }

    private fun observeDownloads() {
        viewModelScope.launch {
            downloadedTracksDao.observeAll().collectLatest { entities ->
                val mapped = withContext(Dispatchers.IO) {
                    entities.map { entity -> entity.toDownloadedTrack(downloadedMediaSize(entity.uri)) }
                }
                _state.update {
                    it.copy(
                        downloads = mapped,
                        downloadStorageBytes = mapped.sumOf { item -> item.sizeBytes.coerceAtLeast(0L) },
                        downloadedTrackIds = mapped.map { item -> item.trackId }.filter(String::isNotBlank).toSet()
                    )
                }
            }
        }
    }

    private fun observeSmartOfflineSettings() {
        viewModelScope.launch {
            preferences.smartOfflineSettingsFlow.collectLatest { settings ->
                val pending = pendingSmartOfflineSettings
                if (pending == null || pending == settings) {
                    _state.update { current ->
                        val latestPending = pendingSmartOfflineSettings
                        if (latestPending != null && latestPending != settings) current
                        else current.copy(smartOfflineSettings = settings)
                    }
                    if (pendingSmartOfflineSettings == settings) {
                        pendingSmartOfflineSettings = null
                    }
                }
            }
        }
    }

    private fun DownloadEntity.toDownloadedTrack(sizeBytes: Long): DownloadedTrack = DownloadedTrack(
        id = id,
        trackId = trackId,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        fileName = fileName,
        uri = uri,
        mimeType = mimeType,
        embeddedMetadata = embeddedMetadata,
        savedAt = savedAt,
        sizeBytes = sizeBytes,
        ownership = DownloadOwnership.fromStorage(ownership),
        artworkUrl = artworkUrl,
        artworkUri = artworkUri
    )

    private fun downloadedMediaSize(rawUri: String): Long {
        if (rawUri.isBlank()) return 0L
        downloadedMediaSizeCache[rawUri]?.let { return it }
        val size = runCatching {
            val uri = Uri.parse(rawUri)
            when (uri.scheme?.lowercase()) {
                "content" -> getApplication<Application>().contentResolver
                    .openAssetFileDescriptor(uri, "r")
                    ?.use { descriptor -> descriptor.length.coerceAtLeast(0L) }
                    ?: 0L
                "file" -> uri.path?.let(::File)?.takeIf(File::isFile)?.length() ?: 0L
                else -> File(rawUri).takeIf(File::isFile)?.length() ?: 0L
            }
        }.getOrDefault(0L)
        if (size > 0L) downloadedMediaSizeCache[rawUri] = size
        return size
    }

    private fun deleteDownloadedMedia(download: DownloadedTrack): Boolean {
        if (download.artworkUri.isNotBlank()) {
            runCatching {
                val artUri = Uri.parse(download.artworkUri)
                if (artUri.scheme?.lowercase() == "file") {
                    artUri.path?.let(::File)?.takeIf { it.exists() }?.delete()
                }
            }
        }
        if (download.uri.isBlank()) return true
        return runCatching {
            val uri = Uri.parse(download.uri)
            when (uri.scheme?.lowercase()) {
                "content" -> {
                    val resolver = getApplication<Application>().contentResolver
                    val deletedRows = resolver.delete(uri, null, null)
                    if (deletedRows > 0) {
                        true
                    } else {
                        resolver.openAssetFileDescriptor(uri, "r")?.use { false } ?: true
                    }
                }
                "file" -> uri.path?.let(::File)?.let { file -> !file.exists() || file.delete() } ?: true
                else -> File(download.uri).let { file -> !file.exists() || file.delete() }
            }
        }.getOrDefault(false)
    }

    private fun onTrackCompleted() {
        if (PlaybackService.isExplicitPauseActive) return
        val snapshot = _state.value
        val current = snapshot.currentTrack ?: return
        if (PlaybackService.isQueueTransitionCompletionSuppressed) return
        if (snapshot.isResolving || playJob?.isActive == true) return
        if (current.isLiveRadio()) {
            recoverLiveRadioStream(
                current,
                playWhenReady = true,
                errorMessage = DerbisLiveRadioCatalog.streamUnavailable(snapshot.languageCode)
            )
            return
        }
        val duration = effectiveDuration(current)
        if (duration > 0L && player.positionMs < (duration - 1_500L).coerceAtLeast(0L)) return
        listenSessionCompleted = true
        recordSmartCompletion(current)
        val nextTrack = queueEngine.next()
        when {
            nextTrack != null -> startResolve(nextTrack, autoRetryWhenOffline = true)
            queueEngine.state.value.radioEnabled -> ensureRadioTail(force = true, playWhenReady = true)
            loopCurrentQueueOnCompletion && queueEngine.state.value.tracks.isNotEmpty() -> {
                val first = queueEngine.select(0, rememberCurrent = true)
                if (first != null) startResolve(first)
            }
            else -> {
                player.pause()
                queueEngine.updatePosition(0L)
                _state.update { it.copy(isPlaying = false, positionMs = 0L) }
            }
        }
    }

    fun toggleRepeat() {
        if (jamController.rejectGuestLocalMutation()) return
        val mode = queueEngine.state.value.repeatMode.nextInCycle()
        queueEngine.setRepeatMode(mode)
        player.setRepeatOne(mode == RepeatMode.One)
        refreshQueuePrefetch()
    }

    /** Video mode is retired; retained as a harmless compatibility hook for old call sites. */
    fun toggleVideoMode() = Unit

    fun selectVideoSubtitle(trackId: String?) {
        val snapshot = _state.value
        if (!snapshot.isVideoMode) return
        val subtitle = snapshot.currentTrack?.videoSubtitleTracks
            ?.firstOrNull { it.id == trackId }
        player.selectVideoSubtitle(subtitle?.id)
        _state.update { it.copy(selectedVideoSubtitleId = subtitle?.id) }
    }

    fun setDefaultVideoQuality(target: VideoQualityTarget) {
        preferences.setVideoQualityTarget(target)
        resolver.invalidateVideoQualitySelection()
    }

    fun selectVideoQuality(targetLabel: String?) {
        val snapshot = _state.value
        val track = snapshot.currentTrack ?: return
        if (!snapshot.isVideoMode) return
        if (track.isLiveRadio() || isLocalPlaybackTrack(track)) return
        if (snapshot.isResolving || snapshot.videoQuality.switching) return
        val manifest = track.playbackManifest ?: return
        val rung = resolveVideoRung(snapshot.videoQuality.ladder, targetLabel, manifest) ?: return
        if (isVideoRungActive(rung, track, manifest)) return

        val positionMs = player.positionMs.coerceAtLeast(0L)
        val shouldPlay = player.isPlaying || snapshot.isPlaying
        val audioPartner = if (rung.progressive) "" else audioPartnerForAdaptiveRung(manifest, track.streamUrl)
        val switchTrack = track.withSelectedVideoQuality(rung, audioPartner)
        applyVideoQualitySwitch(switchTrack, positionMs, shouldPlay, rung.label)
    }

    private fun resolveVideoRung(
        ladder: List<VideoQualityRung>,
        targetLabel: String?,
        manifest: ResolvedPlaybackManifest
    ): VideoQualityRung? {
        if (ladder.isEmpty()) return null
        val rung = if (targetLabel == null) {
            VideoQualityLadder.selectRung(ladder, VideoQualityTarget.AUTO, resolver.videoAutoTargetHeight())
        } else {
            ladder.firstOrNull { it.label == targetLabel }
        } ?: return null
        if (rung.expiresAtMs in 1L..System.currentTimeMillis()) return null
        if (!rung.progressive && manifest.isMuxed &&
            manifest.streams.none { it.kind == PlaybackStreamKind.AUDIO && it.url.isNotBlank() }
        ) {
            return null
        }
        return rung
    }

    private fun isVideoRungActive(
        rung: VideoQualityRung,
        track: Track,
        manifest: ResolvedPlaybackManifest
    ): Boolean {
        val activeRungUrl = when {
            track.videoStreamUrl.isNotBlank() -> track.videoStreamUrl
            manifest.isMuxed -> track.streamUrl
            else -> ""
        }
        return activeRungUrl.isNotBlank() && rung.url == activeRungUrl
    }

    private fun applyVideoQualitySwitch(
        switchTrack: Track,
        positionMs: Long,
        shouldPlay: Boolean,
        activeLabel: String
    ) {
        _state.update {
            it.copy(videoQuality = it.videoQuality.copy(switching = true))
        }
        try {
            repository.replace(switchTrack)
            player.replaceSource(
                track = switchTrack,
                positionMs = positionMs,
                videoMode = true,
                playWhenReady = shouldPlay
            )
            videoRebufferPolicy.reset()
            val currentIndex = queueEngine.state.value.currentIndex
            if (currentIndex >= 0) queueEngine.updateActiveTrackAt(currentIndex, switchTrack)
            queueEngine.updatePosition(positionMs)
            _state.update {
                it.copy(
                    currentTrack = switchTrack,
                    isPlaying = shouldPlay,
                    positionMs = positionMs,
                    bufferedPositionMs = positionMs,
                    videoQuality = it.videoQuality.copy(
                        activeLabel = activeLabel,
                        switching = false
                    )
                )
            }
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            _state.update {
                it.copy(videoQuality = it.videoQuality.copy(switching = false))
            }
        }
    }

    private fun onVideoMidPlayStall() {
        val snapshot = _state.value
        if (!snapshot.isVideoMode) return
        val track = snapshot.currentTrack ?: return
        if (track.isLiveRadio() || isLocalPlaybackTrack(track)) return
        if (snapshot.isResolving || snapshot.videoQuality.switching) return
        val ladder = snapshot.videoQuality.ladder
        if (ladder.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        videoRebufferPolicy.onMidPlayStall(nowMs)
        if (!videoRebufferPolicy.shouldDowngrade(nowMs)) return
        videoRebufferPolicy.reset()
        val activeLabel = snapshot.videoQuality.activeLabel
            ?: VideoQualityLadder.activeLabelFor(track, ladder)
        VideoQualityLadder.rungBelow(ladder, activeLabel)?.let { below ->
            selectVideoQuality(below.label)
        }
    }

    private fun refreshVideoQualityState(track: Track) {
        val videoMode = _state.value.isVideoMode
        val trackChanged = videoQualityTrackId != track.id
        if (trackChanged) {
            videoQualityTrackId = track.id
            videoRebufferPolicy.reset()
        }
        val ladder = if (videoMode && !track.isLiveRadio() && !isLocalPlaybackTrack(track)) {
            track.playbackManifest?.takeIf { track.hasVideoPlaybackPayload() }?.let { manifest ->
                VideoQualityLadder.build(manifest.streams) { descriptor ->
                    resolver.supportsVideoDescriptor(descriptor)
                }
            }.orEmpty()
        } else {
            emptyList()
        }
        val activeLabel = if (ladder.isNotEmpty()) VideoQualityLadder.activeLabelFor(track, ladder) else null
        _state.update {
            it.copy(
                videoQuality = VideoQualityUiState(
                    ladder = ladder,
                    activeLabel = activeLabel,
                    switching = false
                )
            )
        }
    }

    fun resumePlaybackFromShortcut() {
        resumeShortcutJob?.cancel()
        resumeShortcutJob = viewModelScope.launch {
            if (queueRestored.isActive) {
                val restored = withTimeoutOrNull(RESUME_SHORTCUT_RESTORE_TIMEOUT_MS) {
                    queueRestored.await()
                    true
                } == true
                if (!restored) return@launch
            }
            val snapshot = _state.value
            val current = snapshot.currentTrack
            val decision = ResumePlaybackPolicy.decide(
                playing = player.isPlaying || snapshot.isPlaying,
                hasRemotePlayback = PlaybackService.remotePlaybackStateFlow.value.connected || snapshot.jam.isActive,
                currentTrackIsLiveRadio = current?.isLiveRadio() == true,
                restoredTrackAvailable = current != null
            )
            if (decision == ResumePlaybackPolicy.Decision.RESUME) togglePlay()
        }
    }

    private fun recoverPlaybackStream(
        failedTrack: Track,
        positionMs: Long,
        videoMode: Boolean,
        playWhenReady: Boolean,
        errorMessage: String
    ) {
        if (isLocalPlaybackTrack(failedTrack)) {
            player.clearRecoveryState()
            return
        }
        if (errorMessage == STREAM_BUFFERING_STALL_MESSAGE && player.isRendering && _state.value.currentTrack?.id == failedTrack.id) {
            player.clearRecoveryState()
            player.markRecoverySucceeded()
            return
        }
        // Always report and quarantine the failing stream URL (including an alternative HQ stream
        // such as JioSaavn) before checking the pause fence, so the next Play falls back to a
        // working source instead of replaying the dead URL.
        resolver.reportPlaybackFailure(failedTrack, videoMode, errorMessage)
        if (PlaybackService.isExplicitPauseActive) {
            player.clearRecoveryState()
            val currentIndex = queueEngine.state.value.currentIndex
            val cleared = failedTrack.copy(streamUrl = "")
            if (currentIndex >= 0 && queueEngine.state.value.currentTrack?.id == failedTrack.id) {
                queueEngine.updateTrackAt(currentIndex, cleared)
            }
            _state.update { current ->
                current.copy(
                    isResolving = false,
                    isPlaying = false,
                    isAudioRendering = false,
                    currentTrack = current.currentTrack?.let { active ->
                        if (active.id == failedTrack.id) active.copy(streamUrl = "") else active
                    }
                )
            }
            return
        }
        val transitionId = ++streamTransitionId
        modeSwitchJob?.cancel()
        streamRecoveryJob?.cancel()
        _state.update { it.copy(isResolving = true, isPlaying = playWhenReady, isAudioRendering = false, playerError = null) }
        streamRecoveryJob = viewModelScope.launch {
            try {
                val selectedSource = if (videoMode) {
                    preferredVideoPlaybackTrack(failedTrack)
                } else {
                    youtubePlayableTrack(failedTrack)
                }
                val baseTrack = selectedSource?.forModeResolution()
                    ?: failedTrack.forModeResolution()
                val resolved = withContext(Dispatchers.IO) { providerRouter.resolve(baseTrack, videoMode) }
                if (!isActive || transitionId != streamTransitionId) return@launch
                if (PlaybackService.isExplicitPauseActive) {
                    _state.update { it.copy(isResolving = false, isPlaying = false) }
                    return@launch
                }
                if (errorMessage == STREAM_BUFFERING_STALL_MESSAGE && player.isRendering && _state.value.currentTrack?.id == failedTrack.id) {
                    player.clearRecoveryState()
                    player.markRecoverySucceeded()
                    _state.update { it.copy(isResolving = false, isPlaying = true, playerError = null) }
                    return@launch
                }
                val shouldResume = playWhenReady && !PlaybackService.isExplicitPauseActive
                val currentIndex = queueEngine.state.value.currentIndex
                if (currentIndex >= 0) queueEngine.updateTrackAt(currentIndex, resolved)
                repository.replace(resolved)
                player.replaceSource(
                    track = resolved,
                    positionMs = positionMs,
                    videoMode = videoMode,
                    playWhenReady = shouldResume
                )
                queueEngine.updatePosition(positionMs)
                _state.update {
                    it.copy(
                        currentTrack = resolved,
                        isVideoMode = videoMode,
                        selectedVideoSubtitleId = null,
                        isResolving = false,
                        isPlaying = shouldResume,
                        isAudioRendering = false,
                        positionMs = positionMs,
                        bufferedPositionMs = positionMs,
                        durationMs = resolved.durationMs.takeIf { duration -> duration > 0L } ?: it.durationMs,
                        motionArtwork = if (videoMode) null else it.motionArtwork,
                        motionArtworkLoading = if (videoMode) false else it.motionArtworkLoading,
                        playerError = null
                    )
                }
                if (videoMode) {
                    motionArtworkJob?.cancel()
                    motionArtworkPrefetchJob?.cancel()
                    motionArtworkRequestKey = null
                } else {
                    refreshMotionArtworkAround(resolved)
                }
                refreshVideoQualityState(resolved)
                prefetchAlternateMode(resolved, videoMode)
                updateWidget()
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                if (transitionId != streamTransitionId) return@launch
                if (playWhenReady && !PlaybackService.isExplicitPauseActive && isTransientNetworkFailure(error)) {
                    if (PlaybackService.requestBackgroundStreamRecovery(positionMs)) {
                        player.deferRecoveryToService()
                        _state.update {
                            it.copy(
                                isResolving = false,
                                isPlaying = true,
                                isAudioRendering = false,
                                playerError = null
                            )
                        }
                        return@launch
                    }
                }
                val message = cleanPlaybackError(error)
                player.failRecovery(message)
                _state.update { it.copy(isResolving = false, isPlaying = false, isAudioRendering = false, playerError = message) }
            }
        }
    }

    private fun audioModeSource(track: Track): Track? =
        youtubePlayableTrack(audioModeOrigin?.takeIf { it.id == track.id } ?: track)

    private fun prefetchAlternateMode(track: Track, activeVideoMode: Boolean) {
        alternateModePrefetchJob?.cancel()
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings) || track.source.equals("Offline", true)) return
        alternateModePrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            val targetVideoMode = !activeVideoMode
            val selectedSource = if (targetVideoMode) preferredVideoPlaybackTrack(track) else audioModeSource(track)
            val cleanTrack = selectedSource?.forModeResolution()
                ?: return@launch
            val resolved = resolver.prefetch(cleanTrack, targetVideoMode) ?: return@launch
            if (targetVideoMode) {
                runCatching { playbackWarmup.primeVideo(resolved) }
                    .onFailure { Timber.d(it, "alternate video warmup skipped") }
            } else {
                runCatching { playbackWarmup.prime(resolved) }
                    .onFailure { Timber.d(it, "alternate audio warmup skipped") }
            }
        }
    }

    fun toggleAudioNormalization() {
        val enabled = !_state.value.audioNormalization
        preferences.setAudioNormalization(enabled)
        updateAudioSettings(_state.value.audioSettings, audioNormalization = enabled)
    }

    fun toggleShuffle() {
        if (jamController.rejectGuestLocalMutation()) return
        queueEngine.setShuffle(!queueEngine.state.value.shuffleEnabled)
        refreshQueuePrefetch()
    }

    fun cycleSpeed() {
        val steps = listOf(1f, 1.25f, 1.5f, 2f, 0.75f)
        val current = _state.value.audioSettings.playbackSpeed
        val next = steps[(steps.indexOf(current).coerceAtLeast(0) + 1) % steps.size]
        updateAudioSettings(_state.value.audioSettings.copy(playbackSpeed = next))
    }

    fun setEqualizerEnabled(value: Boolean) {
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = value,
                parametricEqualizerEnabled = if (value) false else _state.value.audioSettings.parametricEqualizerEnabled
            )
        )
    }

    fun setEqualizerPreset(presetId: String) {
        val custom = _state.value.audioSettings.customPresets.firstOrNull { it.id == presetId }
        if (custom != null) {
            updateAudioSettings(
                _state.value.audioSettings.copy(
                    equalizerEnabled = true,
                    presetId = custom.id,
                    bandLevels = custom.levels,
                    bassBoost = custom.bassBoost,
                    virtualizer = custom.virtualizer,
                    preampDb = custom.preampDb,
                    parametricEqualizerEnabled = false
                )
            )
            return
        }
        val preset = DerbisAudioPresets.preset(presetId)
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = true,
                presetId = preset.id,
                bandLevels = preset.levels,
                bassBoost = preset.bassBoost,
                virtualizer = preset.virtualizer,
                parametricEqualizerEnabled = false
            )
        )
    }

    fun applyAutoEqImport(profile: AutoEqImporter.ImportedProfile) {
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = true,
                presetId = DerbisAudioPresets.FLAT,
                bandLevels = profile.bandLevels,
                bassBoost = 0,
                virtualizer = 0,
                preampDb = profile.preampDb,
                parametricEqualizerEnabled = false
            )
        )
    }

    fun openAutoEqCatalog() {
        autoEqCatalogController.open()
    }

    fun updateAutoEqCatalogQuery(query: String) {
        autoEqCatalogController.updateQuery(query)
    }

    fun selectAutoEqCatalogEntry(entry: AutoEqCatalogEntry) {
        autoEqCatalogController.select(entry)
    }

    fun dismissAutoEqCatalogProfile() {
        autoEqCatalogController.dismissSelection()
    }

    fun closeAutoEqCatalog() {
        if (autoEqCatalogDelegate.isInitialized()) autoEqCatalogController.close()
    }

    fun saveAutoEqCustomPreset(name: String, profile: AutoEqImporter.ImportedProfile): Boolean {
        val cleanName = name.trim().take(ParametricEqualizer.MAX_NAME_CHARS)
        if (cleanName.isBlank()) return false
        val preset = DerbisAudioPreset(
            id = AutoEqImporter.customPresetId(cleanName, profile),
            fallbackLabel = cleanName,
            levels = profile.bandLevels,
            bassBoost = 0,
            virtualizer = 0,
            preampDb = profile.preampDb
        )
        val existing = _state.value.audioSettings.customPresets
        if (existing.none { it.id == preset.id } && existing.size >= DerbisAudioPresets.MAX_CUSTOM_PRESETS) return false
        val customPresets = existing.filterNot { it.id == preset.id } + preset
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = true,
                presetId = preset.id,
                bandLevels = preset.levels,
                bassBoost = preset.bassBoost,
                virtualizer = preset.virtualizer,
                preampDb = preset.preampDb,
                customPresets = customPresets,
                parametricEqualizerEnabled = false
            )
        )
        return true
    }

    fun setParametricEqualizerEnabled(value: Boolean) {
        val settings = _state.value.audioSettings
        updateAudioSettings(
            settings.copy(
                equalizerEnabled = if (value) false else settings.equalizerEnabled,
                parametricEqualizerEnabled = value,
                activeParametricProfile = settings.activeParametricProfile ?: ParametricEqualizer.defaultProfile
            )
        )
    }

    fun applyParametricAutoEq(profile: ParametricEqProfile) {
        val normalized = profile.normalized() ?: return
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = false,
                parametricEqualizerEnabled = true,
                activeParametricProfile = normalized
            )
        )
    }

    fun selectParametricProfile(profileId: String) {
        val profile = _state.value.audioSettings.customParametricProfiles.firstOrNull { it.id == profileId } ?: return
        applyParametricAutoEq(profile)
    }

    fun saveParametricProfile(name: String, profile: ParametricEqProfile): Boolean {
        val cleanName = name.trim().take(ParametricEqualizer.MAX_NAME_CHARS)
        if (cleanName.isEmpty()) return false
        val normalized = profile.copy(
            id = ParametricEqualizer.profileId(
                prefix = ParametricEqualizer.CUSTOM_PROFILE_PREFIX,
                name = cleanName,
                preampDb = profile.preampDb,
                bands = profile.bands
            ),
            name = cleanName
        ).normalized() ?: return false
        val existing = _state.value.audioSettings.customParametricProfiles
        if (existing.none { it.id == normalized.id } && existing.size >= ParametricEqualizer.MAX_CUSTOM_PROFILES) return false
        val profiles = existing.filterNot { it.id == normalized.id } + normalized
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = false,
                parametricEqualizerEnabled = true,
                activeParametricProfile = normalized,
                customParametricProfiles = profiles
            )
        )
        return true
    }

    fun saveParametricProfileDraft(draft: ParametricEqProfile): Boolean {
        val normalized = draft.copy(name = ParametricProfiles.cleanName(draft.name)).normalized() ?: return false
        if (!ParametricProfiles.isCustom(normalized)) return false
        val settings = _state.value.audioSettings
        if (ParametricProfiles.nameTaken(normalized.name, normalized.id, settings.customParametricProfiles)) return false
        val isNew = settings.customParametricProfiles.none { it.id == normalized.id }
        if (isNew && settings.customParametricProfiles.size >= ParametricEqualizer.MAX_CUSTOM_PROFILES) return false
        val editingActive = settings.activeParametricProfile?.id == normalized.id
        updateAudioSettings(
            settings.copy(
                customParametricProfiles = ParametricProfiles.upsert(settings.customParametricProfiles, normalized),
                activeParametricProfile = if (editingActive) normalized else settings.activeParametricProfile
            )
        )
        return true
    }

    fun duplicateParametricProfile(source: ParametricEqProfile, name: String): ParametricEqProfile? {
        val settings = _state.value.audioSettings
        if (settings.customParametricProfiles.size >= ParametricEqualizer.MAX_CUSTOM_PROFILES) return null
        val copy = ParametricProfiles.duplicate(source, name).normalized() ?: return null
        if (ParametricProfiles.nameTaken(copy.name, copy.id, settings.customParametricProfiles)) return null
        updateAudioSettings(settings.copy(customParametricProfiles = settings.customParametricProfiles + copy))
        return copy
    }

    fun renameParametricProfile(profileId: String, name: String): Boolean {
        val settings = _state.value.audioSettings
        val existing = settings.customParametricProfiles.firstOrNull { it.id == profileId } ?: return false
        val cleanName = ParametricProfiles.cleanName(name)
        if (cleanName.isEmpty() || ParametricProfiles.nameTaken(cleanName, profileId, settings.customParametricProfiles)) return false
        val renamed = existing.copy(name = cleanName)
        updateAudioSettings(
            settings.copy(
                customParametricProfiles = ParametricProfiles.upsert(settings.customParametricProfiles, renamed),
                activeParametricProfile = settings.activeParametricProfile?.let { active ->
                    if (active.id == profileId) active.copy(name = cleanName) else active
                }
            )
        )
        return true
    }

    fun deleteParametricProfile(profileId: String) {
        val settings = _state.value.audioSettings
        if (settings.customParametricProfiles.none { it.id == profileId }) return
        val deletingActive = settings.activeParametricProfile?.id == profileId
        updateAudioSettings(
            settings.copy(
                customParametricProfiles = settings.customParametricProfiles.filterNot { it.id == profileId },
                parametricEqualizerEnabled = settings.parametricEqualizerEnabled && !deletingActive,
                activeParametricProfile = if (deletingActive) null else settings.activeParametricProfile
            )
        )
    }

    fun auditionParametricProfile(draft: ParametricEqProfile?) {
        val settings = _state.value.audioSettings
        val preview = draft?.normalized()
        val effective = if (preview == null) {
            settings
        } else {
            settings.copy(equalizerEnabled = false, parametricEqualizerEnabled = true, activeParametricProfile = preview)
        }
        player.setPremiumAudioSettings(effective, _state.value.audioNormalization)
    }

    fun resetParametricEqualizer() {
        updateAudioSettings(_state.value.audioSettings.withNeutralParametricEqualizer())
    }

    fun setBassBoost(value: Int) {
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = true,
                parametricEqualizerEnabled = false,
                bassBoost = value
            )
        )
    }

    fun setEqualizerBand(index: Int, value: Int) {
        if (index !in 0 until DerbisAudioPresets.bandCount) return
        val levels = _state.value.audioSettings.bandLevels.toMutableList()
        if (levels.size != DerbisAudioPresets.bandCount) return
        levels[index] = value.coerceIn(-100, 100)
        updateAudioSettings(
            _state.value.audioSettings.copy(
                equalizerEnabled = true,
                parametricEqualizerEnabled = false,
                presetId = DerbisAudioPresets.FLAT,
                bandLevels = levels
            )
        )
    }

    fun resetEqualizer() {
        updateAudioSettings(_state.value.audioSettings.withNeutralEqualizer())
    }

    fun setPreampDb(value: Float) {
        updateAudioSettings(_state.value.audioSettings.copy(preampDb = value))
    }

    fun setLimiterEnabled(value: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(limiterEnabled = value))
    }

    fun setEnhancedAudioEnabled(value: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(enhancedAudioEnabled = value))
    }

    fun setAudioOffloadPreference(value: com.yasuda.derbis.domain.AudioOffloadPreference) {
        updateAudioSettings(_state.value.audioSettings.copy(audioOffloadPreference = value))
    }

    fun setPlaybackBuffer(value: PlaybackBufferSettings) {
        updateAudioSettings(_state.value.audioSettings.copy(playbackBuffer = value))
    }

    fun setVirtualizer(value: Int) {
        val settings = _state.value.audioSettings
        updateAudioSettings(settings.copy(equalizerEnabled = !settings.parametricEqualizerEnabled, virtualizer = value))
    }

    fun setDerbis360Enabled(value: Boolean) =
        updateAudioSettings(_state.value.audioSettings.copy(eightDAudioEnabled = value))

    fun setDerbis360Experience(value: Derbis360Experience) =
        updateAudioSettings(_state.value.audioSettings.copy(derbis360Experience = value))

    fun setKaraokeMode(value: Boolean) =
        updateAudioSettings(_state.value.audioSettings.copy(karaokeMode = value))

    fun setMonoEnabled(value: Boolean) =
        updateAudioSettings(_state.value.audioSettings.copy(monoEnabled = value))

    fun setCrossfadeSeconds(seconds: Int) {
        updateAudioSettings(_state.value.audioSettings.copy(crossfadeSeconds = seconds))
    }

    fun setDjSoftMode(value: Boolean) {
        val settings = _state.value.audioSettings
        updateAudioSettings(settings.copy(
            djSoftMode = value,
            crossfadeSeconds = if (value && settings.crossfadeSeconds == 0) 6 else settings.crossfadeSeconds
        ))
    }

    fun setReplayGainEnabled(value: Boolean) {
        setReplayGainMode(if (value) ReplayGainMode.SMART else ReplayGainMode.OFF)
    }

    fun setReplayGainMode(mode: ReplayGainMode) {
        updateAudioSettings(_state.value.audioSettings.withReplayGainMode(mode))
    }

    fun setReplayGainPreampDb(value: Float) {
        updateAudioSettings(_state.value.audioSettings.copy(replayGainPreampDb = value))
    }

    fun setReplayGainPreventClipping(value: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(replayGainPreventClipping = value))
    }

    fun setPlaybackSpeed(value: Float) {
        updateAudioSettings(_state.value.audioSettings.copy(playbackSpeed = value))
    }

    fun setTemporaryPlaybackSpeed(value: Float) {
        val speed = value.coerceIn(0.25f, 3f)
        val pitch = _state.value.audioSettings.pitch
        player.setPlayback(speed, pitch)
        _state.update { it.copy(playbackSpeed = speed) }
    }

    fun setPitch(value: Float) {
        updateAudioSettings(_state.value.audioSettings.copy(pitch = value))
    }

    fun setDolbyAtmosEnabled(value: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(dolbyAtmosEnabled = value))
        resolver.invalidateAudioQualitySelection()
    }

    fun setGaplessEnabled(value: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(gaplessEnabled = value))
    }

    fun setPreloadNextTrack(value: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(preloadNextTrack = value))
        if (value) {
            refreshQueuePrefetch()
        } else {
            prefetchJob?.cancel()
            PlaybackService.clearPreparedQueueNext()
        }
    }

    fun setAdvancedQueuePrefetchTracks(value: Int) {
        updateAudioSettings(_state.value.audioSettings.copy(advancedQueuePrefetchTracks = value))
        if (_state.value.isPlaying) syncAdvancedQueuePrefetch() else cancelAdvancedQueuePrefetch()
    }

    fun setAdvancedQueuePrefetchOnMobileData(enabled: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(advancedQueuePrefetchOnMobileData = enabled))
        if (_state.value.isPlaying) syncAdvancedQueuePrefetch() else cancelAdvancedQueuePrefetch()
    }

    fun setAaudioOutputEnabled(value: Boolean) {
        updateAudioSettings(_state.value.audioSettings.copy(aaudioOutputEnabled = value))
    }

    /**
     * Applies a whole audio settings object at once — used by the audio pipeline's device
     * optimizer, which moves several knobs together and would otherwise race the individual
     * setters against each other.
     */
    fun applyAudioSettings(next: DerbisAudioSettings, audioNormalization: Boolean = _state.value.audioNormalization) {
        updateAudioSettings(next, audioNormalization)
    }

    private fun updateAudioSettings(next: DerbisAudioSettings, audioNormalization: Boolean = _state.value.audioNormalization) {
        val normalized = next.normalized()
        audioSettingsPersistJob?.cancel()
        audioSettingsPersistence.schedule(normalized)
        audioSettingsPersistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(120L)
            audioSettingsPersistence.persist(normalized)
        }
        player.setPremiumAudioSettings(normalized, audioNormalization)
        player.setPlayback(normalized.playbackSpeed, normalized.pitch)
        _state.update { it.copy(audioSettings = normalized, playbackSpeed = normalized.playbackSpeed, audioNormalization = audioNormalization) }
    }


    fun openAudioQualityPanel() {
        _state.update { it.copy(showAudioQualityPanel = true) }
    }

    fun closeAudioQualityPanel() {
        closeAutoEqCatalog()
        _state.update { it.copy(showAudioQualityPanel = false) }
    }

    fun setAudioQuality(value: String) {
        val normalized = DerbisAudioQuality.normalize(value)
        preferences.setAudioQuality(normalized)
        resolver.setAudioQuality(normalized)
        _state.update { it.copy(audioQuality = normalized) }
    }

    fun setHighQualityAudioMode(mode: HighQualityAudioMode) {
        preferences.setHighQualityAudioMode(mode)
        resolver.setHighQualityAudioMode(mode)
        _state.update { it.copy(highQualityAudioMode = mode) }
    }

    fun openSleepTimer() {
        _state.update { it.copy(showSleepTimer = true) }
    }

    fun closeSleepTimer() {
        _state.update { it.copy(showSleepTimer = false) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        PlaybackService.startSleepTimer(minutes)
    }

    fun setSleepTimerEndOfTrack() {
        PlaybackService.startSleepTimerEndOfTrack()
    }

    fun cancelSleepTimer() {
        PlaybackService.cancelSleepTimer()
    }

    fun setProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { profilePhotoStore.save(uri) }
                    .onFailure { Timber.w(it, "Profile photo import failed") }
                    .getOrNull()
            }
            if (saved == null) {
                Toast.makeText(
                    getApplication<Application>(),
                    DerbisStrings.forCode(_state.value.languageCode).profilePhotoFailed,
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            _state.update {
                it.copy(profilePhotoPath = saved.absolutePath, profilePhotoVersion = System.currentTimeMillis())
            }
        }
    }

    fun clearProfilePhoto() {
        viewModelScope.launch {
            val cleared = withContext(Dispatchers.IO) { profilePhotoStore.clear() }
            if (cleared) {
                _state.update { it.copy(profilePhotoPath = "", profilePhotoVersion = 0L) }
            }
        }
    }

    fun loadOnboardingArtwork(languageCode: String) {
        val code = DerbisLanguageCatalog.normalize(languageCode)
        if (onboardingArtworkLanguage == code && onboardingArtworkJob?.isActive == true) return
        if (onboardingArtworkLanguage == code && _onboardingArtwork.value.isNotEmpty()) return
        onboardingArtworkLanguage = code
        onboardingArtworkJob?.cancel()
        _onboardingArtwork.value = emptyMap()
        val tastes = moodEngine.tastesForLanguage(code)
        onboardingArtworkJob = viewModelScope.launch {
            val gate = Semaphore(4)
            tastes.forEach { taste ->
                launch {
                    val portraits = gate.withPermit { onboardingPortraitsFor(taste.id, taste.query, code) }
                    if (portraits.isNotEmpty()) {
                        _onboardingArtwork.update { current ->
                            current + (taste.id to distinctOnboardingPortraits(portraits, current - taste.id))
                        }
                    }
                }
            }
        }
    }

    private suspend fun onboardingPortraitsFor(tasteId: String, query: String, languageCode: String): List<String> {
        val searchTerm = ONBOARDING_TASTE_ARTISTS[tasteId]?.firstOrNull() ?: query
        val fastCovers = fetchLightweightAlbumCovers(searchTerm)
        if (fastCovers.isNotEmpty()) return fastCovers
        val tracks = runCatchingPreservingCancellation {
            repository.search(searchTerm, limit = 3, languageCode = languageCode)
        }.getOrNull().orEmpty()
        return tracks
            .mapNotNull { track -> track.thumbnailUrl.ifBlank { track.largeThumbnailUrl }.takeIf { it.isNotBlank() } }
            .distinct()
            .take(3)
    }

    private suspend fun fetchLightweightAlbumCovers(term: String): List<String> = withContext(Dispatchers.IO) {
        val clean = term.trim()
        if (clean.isBlank()) return@withContext emptyList()
        runCatching {
            val encoded = java.net.URLEncoder.encode(clean, "UTF-8")
            val conn = (java.net.URL("https://itunes.apple.com/search?term=$encoded&entity=album&limit=3").openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 3_500
                readTimeout = 3_500
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val results = org.json.JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until results.length()) {
                        val art = results.optJSONObject(i)?.optString("artworkUrl100").orEmpty().trim()
                        if (art.isNotBlank()) add(art.replace("100x100bb", "300x300bb"))
                    }
                }.distinct()
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    fun dismissYoutubeMusicIntro() {
        if (!_state.value.youtubeMusicIntroPending) return
        preferences.setYoutubeMusicIntroSeen()
        _state.update { it.copy(youtubeMusicIntroPending = false) }
    }

    fun loadOnboardingArtworkForCountry(countryCode: String) {
        val normalizedCountry = countryCode.trim().uppercase(Locale.ROOT).take(2)
        if (normalizedCountry.length == 2) {
            com.yasuda.derbis.domain.DerbisContentLocales.setPreferredCountry(normalizedCountry)
            loadOnboardingArtwork(com.yasuda.derbis.domain.DerbisContentLocales.languageCodeForCountry(normalizedCountry))
        }
    }

    fun completeOnboarding(
        name: String,
        tasteIds: Set<String>,
        languageCode: String,
        countryCode: String = "",
        avatarIconId: String = com.yasuda.derbis.feature.collab.CollabAvatarIcon.Cat.id
    ) {
        onboardingArtworkJob?.cancel()
        onboardingArtworkJob = null
        onboardingArtworkLanguage = null
        _onboardingArtwork.value = emptyMap()
        val normalizedCountry = countryCode.trim().uppercase(Locale.ROOT).take(2)
        val normalizedLanguage = DerbisLanguageCatalog.normalize(languageCode)
        preferences.setLanguageCode(normalizedLanguage)
        val trimmedName = name.trim()
        preferences.setUserName(trimmedName)
        if (normalizedCountry.length == 2) {
            preferences.setContentCountry(normalizedCountry)
            com.yasuda.derbis.domain.DerbisContentLocales.setPreferredCountry(normalizedCountry)
            val matchedChartRegion = ChartsCatalog.regions.firstOrNull {
                it.country.equals(normalizedCountry, ignoreCase = true) ||
                    it.id.equals(normalizedCountry, ignoreCase = true)
            }
            if (matchedChartRegion != null) {
                preferences.setChartRegionId(matchedChartRegion.id)
                _state.update { it.copy(selectedChartId = matchedChartRegion.id) }
            }
        }
        runCatching {
            val existingColor = com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.profile.value.colorHex
            com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.updateProfile(
                name = trimmedName.ifBlank { "Listener" },
                avatarIcon = com.yasuda.derbis.feature.collab.CollabAvatarIcon.fromId(avatarIconId),
                colorHex = existingColor
            )
        }
        preferences.setOnboarded(tasteIds)
        preferences.setYoutubeMusicIntroSeen()
        _state.update { it.copy(showOnboarding = false, youtubeMusicIntroPending = false, userName = trimmedName) }
        applyLanguageContent(normalizedLanguage, refreshRemote = true)
    }

    private fun observeConnectivity() {
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            withContext(Dispatchers.IO) { DerbisNetworkIntelligence.initialize(appContext) }
            DerbisNetworkIntelligence.internetAvailable
                .map { available -> !available }
                .distinctUntilChanged()
                .collect(::applyDeviceOfflineState)
        }
    }

    private fun applyDeviceOfflineState(offline: Boolean) {
        val previouslyOffline = _state.value.isDeviceOffline
        if (previouslyOffline == offline) return
        if (offline) {
            homeFeedJob?.cancel()
            chartsJob?.cancel()
            homeAlbumsJob?.cancel()
            homeArtistsJob?.cancel()
        }
        _state.update { current ->
            if (current.isDeviceOffline == offline) {
                current
            } else if (offline) {
                current.copy(
                    isDeviceOffline = true,
                    isLoadingHome = false,
                    isLoadingCharts = false,
                    homeAlbumsLoading = false,
                    homeArtistsLoading = false,
                    homeError = null
                )
            } else {
                current.copy(isDeviceOffline = false)
            }
        }
        if (HomeOfflinePolicy.shouldRecoverOnReconnect(previouslyOffline, offline)) {
            refreshRemoteHomeContent()
        }
    }

    private fun clearRemoteHomeLoadingFlags() {
        _state.update { current ->
            if (!current.isLoadingHome && !current.homeAlbumsLoading) {
                current
            } else {
                current.copy(isLoadingHome = false, homeAlbumsLoading = false)
            }
        }
    }

    private fun refreshRemoteHomeContent() {
        loadHomeFeed()
        loadCharts(_state.value.selectedChartId)
        refreshHomeArtists()
    }

    suspend fun refreshHomeAndAwait() {
        retryHomeContent()
        withTimeoutOrNull(HOME_PULL_REFRESH_TIMEOUT_MS) {
            listOfNotNull(homeFeedJob, chartsJob).joinAll()
        }
    }

    fun retryHomeContent() {
        DerbisNetworkIntelligence.refreshInternetAvailability()
        val offline = !DerbisNetworkIntelligence.internetAvailable.value
        val recovered = HomeOfflinePolicy.shouldRecoverOnReconnect(_state.value.isDeviceOffline, offline)
        applyDeviceOfflineState(offline)
        if (offline || recovered) return
        refreshRemoteHomeContent()
    }

    private fun loadHomeFeed(deferUntilHomeIdle: Boolean = false) {
        if (!HomeOfflinePolicy.shouldAttemptRemoteRefresh(_state.value.isDeviceOffline)) {
            homeFeedJob?.cancel()
            clearRemoteHomeLoadingFlags()
            return
        }

        ensureMusicVideosLoaded()
        val requestGeneration = homeFeedRequestGeneration.incrementAndGet()
        homeFeedJob?.cancel()
        homeFeedJob = viewModelScope.launch {
            val initialState = _state.value
            val languageCode = initialState.languageCode
            val hasVisibleHome = initialState.homeSections.isNotEmpty() || initialState.tracks.isNotEmpty()

            if (!isActive || !isHomeFeedRequestCurrent(requestGeneration, languageCode)) return@launch
            beginHomeFeedRefresh(languageCode, hasVisibleHome)

            val networkSections = fetchHomeFeedSections(languageCode)
            if (!isActive || !isHomeFeedRequestCurrent(requestGeneration, languageCode)) return@launch

            val sanitizedSections = withContext(Dispatchers.Default) {
                HomeRefreshStability.sanitizeSections(networkSections)
            }
            if (sanitizedSections.isEmpty()) {
                handleEmptyHomeFeed(
                    languageCode = languageCode,
                    requestGeneration = requestGeneration,
                    deferUntilHomeIdle = deferUntilHomeIdle,
                    hasVisibleHome = hasVisibleHome
                )
                return@launch
            }

            val previewMerge = withContext(Dispatchers.Default) {
                HomeRefreshStability.mergeSections(
                    previous = _state.value.homeSections,
                    incoming = sanitizedSections,
                    allowStructuralChanges = canApplyHomeStructuralChanges()
                )
            }
            withContext(Dispatchers.IO) {
                preferences.saveHomeSections(sanitizedSections, languageCode)
            }
            if (previewMerge.changed && (deferUntilHomeIdle || (homeScreenActive && homeScrollInProgress))) {
                awaitHomeUiIdle()
            }
            if (!isActive || !isHomeFeedRequestCurrent(requestGeneration, languageCode)) return@launch

            val (mergeBaseSections, mergeResult) = stableHomeMerge(sanitizedSections)
            val visibleTracks = withContext(Dispatchers.Default) {
                mergeResult.visible.flatMap { it.tracks }.distinctBy { it.id }
            }
            if (visibleTracks.isEmpty()) {
                publishHomeUnavailable(languageCode)
                return@launch
            }

            val instantAlbums = homeInstantAlbums(_state.value, visibleTracks)
            if (
                !publishHomeFeed(
                    languageCode = languageCode,
                    mergeBaseSections = mergeBaseSections,
                    mergeResult = mergeResult,
                    instantAlbums = instantAlbums,
                    visibleTracks = visibleTracks
                )
            ) {
                stopHomeLoading(languageCode)
                return@launch
            }

            finishHomeFeedRefresh(
                languageCode = languageCode,
                mergeResult = mergeResult,
                visibleTracks = visibleTracks,
                deferUntilHomeIdle = deferUntilHomeIdle
            )
        }
    }

    private fun isHomeFeedRequestCurrent(requestGeneration: Long, languageCode: String): Boolean {
        return homeFeedRequestGeneration.get() == requestGeneration &&
            _state.value.languageCode == languageCode
    }

    private fun beginHomeFeedRefresh(languageCode: String, hasVisibleHome: Boolean) {
        _state.update { current ->
            if (current.languageCode != languageCode) {
                current
            } else {
                current.copy(
                    isLoadingHome = HomeOfflinePolicy.remoteLoading(!hasVisibleHome, current.isDeviceOffline),
                    homeError = null
                )
            }
        }
    }

    private suspend fun fetchHomeFeedSections(languageCode: String): List<HomeSection> {
        return try {
            repository.homeFeed(languageCode)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Timber.w(error, "Home feed refresh failed")
            emptyList()
        }
    }

    private suspend fun handleEmptyHomeFeed(
        languageCode: String,
        requestGeneration: Long,
        deferUntilHomeIdle: Boolean,
        hasVisibleHome: Boolean
    ) {
        loadHomeAlbums(languageCode, deferUntilHomeIdle)
        if (hasVisibleHome) {
            stopHomeLoading(languageCode)
        } else {
            loadFallbackHome(
                languageCode = languageCode,
                requestGeneration = requestGeneration,
                deferUntilHomeIdle = deferUntilHomeIdle
            )
        }
    }

    private suspend fun stableHomeMerge(
        sanitizedSections: List<HomeSection>
    ): Pair<List<HomeSection>, HomeSectionMergeResult> {
        var mergeBaseSections = _state.value.homeSections
        var mergeResult = withContext(Dispatchers.Default) {
            HomeRefreshStability.mergeSections(
                previous = mergeBaseSections,
                incoming = sanitizedSections,
                allowStructuralChanges = canApplyHomeStructuralChanges()
            )
        }
        if (_state.value.homeSections != mergeBaseSections) {
            mergeBaseSections = _state.value.homeSections
            mergeResult = withContext(Dispatchers.Default) {
                HomeRefreshStability.mergeSections(
                    previous = mergeBaseSections,
                    incoming = sanitizedSections,
                    allowStructuralChanges = canApplyHomeStructuralChanges()
                )
            }
        }
        return mergeBaseSections to mergeResult
    }

    private fun publishHomeUnavailable(languageCode: String) {
        val unavailableMessage = DerbisStrings.forCode(languageCode).homeRemoteUnavailable
        _state.update { current ->
            if (current.languageCode != languageCode) {
                current
            } else {
                current.copy(
                    isLoadingHome = false,
                    homeError = if (current.homeSections.isEmpty() && current.tracks.isEmpty()) {
                        HomeOfflinePolicy.homeErrorAfterRemoteFailure(
                            deviceOffline = current.isDeviceOffline,
                            fallback = unavailableMessage
                        )
                    } else {
                        current.homeError
                    }
                )
            }
        }
    }

    private suspend fun homeInstantAlbums(
        latestState: DerbisUiState,
        visibleTracks: List<Track>
    ): List<AlbumHit> {
        return latestState.homeAlbums.ifEmpty {
            withContext(Dispatchers.Default) {
                instantAlbumRecommendationsFromTracks(
                    primary = latestState.recentListens + latestState.recentSearches + latestState.favorites,
                    secondary = latestState.personalOrbitTracks + visibleTracks,
                    limit = HOME_ALBUM_RECOMMENDATION_LIMIT,
                    profile = latestState.smartProfile
                )
            }
        }
    }

    private fun publishHomeFeed(
        languageCode: String,
        mergeBaseSections: List<HomeSection>,
        mergeResult: HomeSectionMergeResult,
        instantAlbums: List<AlbumHit>,
        visibleTracks: List<Track>
    ): Boolean {
        while (true) {
            val current = _state.value
            if (
                current.languageCode != languageCode ||
                current.homeSections != mergeBaseSections
            ) {
                return false
            }

            val updated = if (
                !mergeResult.changed &&
                current.homeAlbums == instantAlbums &&
                current.tracks == visibleTracks &&
                !current.isLoadingHome &&
                current.homeError == null
            ) {
                current
            } else {
                current.copy(
                    homeSections = if (mergeResult.changed) mergeResult.visible else current.homeSections,
                    homeAlbums = instantAlbums,
                    homeAlbumsLoading = instantAlbums.isEmpty(),
                    tracks = visibleTracks,
                    isLoadingHome = false,
                    homeError = null,
                    cacheReport = repository.cacheReport()
                )
            }
            if (updated === current || _state.compareAndSet(current, updated)) return true
        }
    }

    private fun stopHomeLoading(languageCode: String) {
        _state.update { current ->
            if (current.languageCode == languageCode && current.isLoadingHome) {
                current.copy(isLoadingHome = false)
            } else {
                current
            }
        }
    }

    private fun finishHomeFeedRefresh(
        languageCode: String,
        mergeResult: HomeSectionMergeResult,
        visibleTracks: List<Track>,
        deferUntilHomeIdle: Boolean
    ) {
        pendingHomeSectionsSnapshot.set(mergeResult.deferredStructural)
        if (mergeResult.deferredStructural != null) {
            scheduleDeferredHomeSnapshotApply()
        }

        persistHomeSnapshot()
        val startupPlan = homeStartupWorkPlan()
        if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
            viewModelScope.launch(Dispatchers.IO) {
                if (deferUntilHomeIdle) awaitHomeUiIdle(startupPlan)
                DerbisArtworkCache.preloadHome(
                    getApplication<Application>().applicationContext,
                    visibleTracks,
                    startupPlan.refreshedArtworkCount
                )
            }
            prefetchTop(visibleTracks, HOME_STARTUP_STREAM_PREFETCH_COUNT, respectHomeScroll = deferUntilHomeIdle)
            refreshOfficialMetadataBatch(visibleTracks, HOME_STARTUP_METADATA_REFRESH_COUNT, deferUntilHomeIdle)
        }
        loadHomeAlbums(languageCode, deferUntilHomeIdle)
        refreshHomeResonanceIfStale()
    }

    private fun loadHomeAlbums(languageCode: String, deferUntilHomeIdle: Boolean = false) {
        val requestGeneration = homeAlbumsRequestGeneration.incrementAndGet()
        homeAlbumsJob?.cancel()
        homeAlbumsJob = viewModelScope.launch {
            val initialState = _state.value
            if (initialState.languageCode != languageCode) return@launch

            if (initialState.homeAlbums.isEmpty()) {
                val instantAlbums = instantAlbumRecommendations(initialState)
                    .take(HOME_ALBUM_RECOMMENDATION_LIMIT)
                _state.update { current ->
                    if (current.languageCode != languageCode || current.homeAlbums.isNotEmpty()) current
                    else current.copy(
                        homeAlbums = instantAlbums,
                        homeAlbumsLoading = instantAlbums.isEmpty()
                    )
                }
            } else if (initialState.homeAlbumsLoading) {
                _state.update { current ->
                    if (current.languageCode == languageCode) current.copy(homeAlbumsLoading = false) else current
                }
            }

            val startupPlan = homeStartupWorkPlan()
            if (deferUntilHomeIdle) {
                delay(startupPlan.albumStartDelayMs)
                awaitHomeUiIdle(startupPlan)
                if (
                    !isActive ||
                    homeAlbumsRequestGeneration.get() != requestGeneration ||
                    _state.value.languageCode != languageCode
                ) return@launch
            }
            val seeds = albumRecommendationSeeds(_state.value).let { candidates ->
                if (deferUntilHomeIdle) candidates.take(startupPlan.albumSeedCount) else candidates
            }
            val remoteLimit = if (deferUntilHomeIdle) {
                maxOf(HOME_ALBUM_RECOMMENDATION_LIMIT, startupPlan.albumCandidateCount)
            } else {
                HOME_ALBUM_REMOTE_CANDIDATE_LIMIT
            }
            val remoteConcurrency = if (deferUntilHomeIdle) {
                startupPlan.albumConcurrency
            } else {
                HOME_ALBUM_REMOTE_CONCURRENCY
            }
            val albums = try {
                repository.homeAlbums(
                    languageCode = languageCode,
                    limit = remoteLimit,
                    seeds = seeds,
                    concurrency = remoteConcurrency
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.w(error, "Personalized home albums failed")
                emptyList()
            }
            if (
                !isActive ||
                homeAlbumsRequestGeneration.get() != requestGeneration ||
                _state.value.languageCode != languageCode
            ) return@launch
            if (albums.isEmpty()) {
                _state.update { current ->
                    if (current.languageCode == languageCode && current.homeAlbumsLoading) {
                        current.copy(homeAlbumsLoading = false)
                    } else {
                        current
                    }
                }
                return@launch
            }

            val latestState = _state.value
            val latestInstantAlbums = instantAlbumRecommendations(latestState)
            val rankedAlbums = withContext(Dispatchers.Default) {
                rankAlbumRecommendations(
                    remote = albums,
                    instant = latestInstantAlbums,
                    state = latestState,
                    limit = HOME_ALBUM_RECOMMENDATION_LIMIT
                ).ifEmpty { latestInstantAlbums.take(HOME_ALBUM_RECOMMENDATION_LIMIT) }
            }
            if (rankedAlbums.isEmpty()) {
                _state.update { current ->
                    if (current.languageCode == languageCode && current.homeAlbumsLoading) {
                        current.copy(homeAlbumsLoading = false)
                    } else {
                        current
                    }
                }
                return@launch
            }

            withContext(Dispatchers.IO) {
                preferences.saveHomeAlbums(rankedAlbums, languageCode)
            }
            if (deferUntilHomeIdle && _state.value.homeAlbums != rankedAlbums) awaitHomeUiIdle()
            if (
                !isActive ||
                homeAlbumsRequestGeneration.get() != requestGeneration ||
                _state.value.languageCode != languageCode
            ) return@launch

            _state.update { current ->
                if (current.languageCode != languageCode) current
                else if (current.homeAlbums == rankedAlbums && !current.homeAlbumsLoading) current
                else current.copy(homeAlbums = rankedAlbums, homeAlbumsLoading = false)
            }
        }
    }

    private fun albumRecommendationSeeds(state: DerbisUiState): List<AlbumRecommendationSeed> {
        val seeds = LinkedHashMap<String, AlbumRecommendationSeed>()
        fun put(seed: AlbumRecommendationSeed) {
            val cleanQuery = seed.query.trim()
            val normalized = seed.copy(
                query = cleanQuery,
                artist = seed.artist.trim(),
                album = seed.album.trim(),
                browseId = seed.browseId.trim(),
                moodTags = seed.moodTags.map { it.trim() }.filter { it.length >= 2 }.toSet(),
                weight = seed.weight.coerceIn(0, 2_000)
            )
            if (normalized.query.length < 2 && normalized.browseId.isBlank()) return
            val key = albumRecommendationSeedDeduplicationKey(normalized)
            if (key.isBlank()) return
            val existing = seeds[key]
            if (existing == null || normalized.weight > existing.weight) seeds[key] = normalized
        }
        fun putTrack(track: Track, baseWeight: Int) {
            val canonicalAlbum = homeAlbumHitFromTrack(track)
            if (canonicalAlbum != null && isUsefulRecommendationArtist(canonicalAlbum.artist)) {
                put(
                    AlbumRecommendationSeed(
                        query = canonicalAlbum.query,
                        artist = canonicalAlbum.artist,
                        album = canonicalAlbum.title,
                        browseId = canonicalAlbum.browseId,
                        weight = baseWeight + 60
                    )
                )
            } else {
                val album = track.album.trim()
                if (
                    track.albumBrowseId.isNotBlank() &&
                    isUsefulRecommendationAlbum(album, track.title)
                ) {
                    val verifiedFallbackArtist = homeAlbumArtistFromTrack(track).orEmpty()
                    put(
                        AlbumRecommendationSeed(
                            query = listOf(album, verifiedFallbackArtist, "album")
                                .filter(String::isNotBlank)
                                .joinToString(" "),
                            artist = verifiedFallbackArtist,
                            album = album,
                            browseId = track.albumBrowseId.trim(),
                            weight = baseWeight + 45
                        )
                    )
                }
            }

            val artist = track.artist.trim()
            if (!isUsefulRecommendationArtist(artist)) return
            put(
                AlbumRecommendationSeed(
                    query = "$artist album",
                    artist = artist,
                    weight = baseWeight
                )
            )
        }

        state.smartProfile.topAlbums.take(6).forEachIndexed { index, profileSeed ->
            val parts = profileSeed.label.split(" • ", limit = 2)
            val album = parts.getOrNull(0).orEmpty().trim()
            val artist = parts.getOrNull(1).orEmpty().trim()
            if (isUsefulRecommendationAlbum(album, "") && isUsefulRecommendationArtist(artist)) {
                put(
                    AlbumRecommendationSeed(
                        query = profileSeed.query.ifBlank { "$album $artist album" },
                        artist = artist,
                        album = album,
                        weight = 520 + profileSeed.weight.coerceIn(0, 1_000) / 4 - index * 8
                    )
                )
            }
        }
        state.smartProfile.topArtists.take(8).forEachIndexed { index, profileSeed ->
            val artist = profileSeed.label.trim()
            if (isUsefulRecommendationArtist(artist)) {
                put(
                    AlbumRecommendationSeed(
                        query = profileSeed.query.ifBlank { "$artist album" },
                        artist = artist,
                        weight = 440 + profileSeed.weight.coerceIn(0, 1_000) / 5 - index * 8
                    )
                )
            }
        }
        state.currentTrack?.let { putTrack(it, 420) }
        state.recentListens.take(12).forEachIndexed { index, track -> putTrack(track, 390 - index * 9) }
        state.favorites.take(12).forEachIndexed { index, track -> putTrack(track, 340 - index * 7) }
        state.recentSearches.take(8).forEachIndexed { index, track -> putTrack(track, 210 - index * 6) }

        var directSeeds = seeds.values.count { it.artist.isNotBlank() || it.album.isNotBlank() }
        if (directSeeds in 1..5) {
            state.personalOrbitTracks.take(8).forEachIndexed { index, track -> putTrack(track, 170 - index * 6) }
            directSeeds = seeds.values.count { it.artist.isNotBlank() || it.album.isNotBlank() }
        }
        if (directSeeds < 4) {
            state.smartProfile.topMoods.take(2).forEachIndexed { index, profileSeed ->
                val mood = profileSeed.label.trim()
                if (mood.length >= 2) {
                    put(
                        AlbumRecommendationSeed(
                            query = "$mood album",
                            moodTags = setOf(mood),
                            weight = 120 + profileSeed.weight.coerceIn(0, 600) / 8 - index * 8
                        )
                    )
                }
            }
        }
        val values = seeds.values.toList()
        val albumSeeds = values.filter { it.album.isNotBlank() }.sortedByDescending { it.weight }
        val artistSeeds = values.filter { it.album.isBlank() && it.artist.isNotBlank() }.sortedByDescending { it.weight }
        val moodSeeds = values.filter { it.artist.isBlank() && it.album.isBlank() }.sortedByDescending { it.weight }
        val selected = LinkedHashSet<AlbumRecommendationSeed>()
        selected.addAll(albumSeeds.take(5))
        selected.addAll(artistSeeds.take(6))
        selected.addAll(moodSeeds.take(1))
        values.sortedByDescending { it.weight }.forEach { seed ->
            if (selected.size < HOME_ALBUM_SEED_LIMIT) selected += seed
        }
        return selected.take(HOME_ALBUM_SEED_LIMIT)
    }

    private fun rankAlbumRecommendations(
        remote: List<AlbumHit>,
        instant: List<AlbumHit>,
        state: DerbisUiState,
        limit: Int
    ): List<AlbumHit> {
        val candidates = mergeAlbums(remote, instant)
            .filter(::isCanonicalHomeAlbumHit)
            .filter { isPlausibleYoutubeMusicAlbumTitle(it.title) }
        if (candidates.isEmpty()) return emptyList()
        val allSeeds = albumRecommendationSeeds(state)
        val directSeeds = allSeeds.filter { it.artist.isNotBlank() || it.album.isNotBlank() }
        val scoringSeeds = directSeeds.ifEmpty { allSeeds }
        if (scoringSeeds.isEmpty()) return candidates.take(limit)

        val ranked: List<Pair<AlbumHit, Int>> = candidates.mapNotNull { album: AlbumHit ->
            val score: Int = scoringSeeds.maxOfOrNull { seed: AlbumRecommendationSeed ->
                val match = derbisAlbumRecommendationMatchScore(album, seed)
                if (match == DERBIS_REJECTED_ALBUM_RECOMMENDATION_SCORE) DERBIS_REJECTED_ALBUM_RECOMMENDATION_SCORE
                else seed.weight + match
            } ?: DERBIS_REJECTED_ALBUM_RECOMMENDATION_SCORE
            if (score == DERBIS_REJECTED_ALBUM_RECOMMENDATION_SCORE) null else Pair(album, score)
        }.sortedWith(
            compareByDescending<Pair<AlbumHit, Int>> { scored -> scored.second }
                .thenByDescending { scored -> scored.first.metadataConfidence }
                .thenBy { scored -> albumRecommendationTextKey(scored.first.artist) }
                .thenBy { scored -> albumRecommendationTextKey(scored.first.title) }
        )
        if (ranked.isEmpty()) return candidates.take(limit)

        val distinctSeedArtists = directSeeds
            .map { albumRecommendationTextKey(it.artist) }
            .filter { it.isNotBlank() }
            .distinct()
            .size
        val maxPerArtist = if (distinctSeedArtists <= 2) 4 else 2
        val artistCounts = HashMap<String, Int>()
        val selected = ArrayList<AlbumHit>(limit)
        ranked.forEach { scored: Pair<AlbumHit, Int> ->
            if (selected.size >= limit) return@forEach
            val album: AlbumHit = scored.first
            val artistKey = albumRecommendationTextKey(album.artist)
            val count = artistCounts[artistKey] ?: 0
            if (count < maxPerArtist) {
                selected.add(album)
                artistCounts[artistKey] = count + 1
            }
        }
        if (selected.size < limit) {
            candidates.asSequence()
                .filterNot { candidate: AlbumHit ->
                    selected.any { selectedAlbum: AlbumHit ->
                        albumRecommendationDeduplicationKey(selectedAlbum) == albumRecommendationDeduplicationKey(candidate)
                    }
                }
                .take(limit - selected.size)
                .forEach { candidate: AlbumHit -> selected.add(candidate) }
        }
        return selected
    }

    private fun isUsefulRecommendationArtist(value: String): Boolean {
        val key = albumRecommendationTextKey(value)
        if (key.length < 2) return false
        return key !in setOf("youtube", "youtube music", "various artists", "artisti vari", "unknown artist")
    }

    private fun isUsefulRecommendationAlbum(album: String, trackTitle: String): Boolean {
        if (!isPlausibleYoutubeMusicAlbumTitle(album)) return false
        val key = albumRecommendationTextKey(album)
        if (key.length < 2) return false
        if (key == albumRecommendationTextKey(trackTitle) && trackTitle.isNotBlank()) return false
        if (key in setOf("youtube", "youtube music", "single", "singolo", "ep")) return false
        return !key.endsWith(" single") && !key.endsWith(" singolo") && !key.endsWith(" ep")
    }

    fun openSettings() {
        _state.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        _state.update { it.copy(showSettings = false) }
    }

    /**
     * Asks GitHub for the release this build should be comparing against.
     *
     * [silent] is the automatic check that runs shortly after a cold start: it never posts a
     * message, it respects a dismissal, and it is skipped entirely when a check already ran
     * inside [AUTO_UPDATE_CHECK_INTERVAL_MS]. A manual check from Settings always runs, so
     * "check now" means now.
     */
    fun checkForUpdates(silent: Boolean = false) {
        if (!BuildConfig.UPSTREAM_UPDATES_ENABLED) return
        if (updateJob?.isActive == true) return
        if (silent && System.currentTimeMillis() - preferences.lastUpdateCheckMs() < AUTO_UPDATE_CHECK_INTERVAL_MS) {
            return
        }
        updateJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isCheckingUpdates = true,
                    updateMessage = if (silent) it.updateMessage else null
                )
            }
            val result = runCatching { appUpdateRepository.latest() }
            result.onSuccess { info ->
                preferences.setLastUpdateCheckMs(System.currentTimeMillis())
                // Dismissals are remembered per release tag. A version name is not unique -
                // two different prebuilds can both be called 1.5.0 - and the old key made
                // dismissing one hide the other. The name stays as the fallback for a
                // dismissal written before tags were stored.
                val dismissedTag = preferences.dismissedUpdateTag()
                val dismissedVersion = preferences.dismissedUpdateVersion()
                val dismissed = info.latestTag.isNotBlank() &&
                    (dismissedTag == info.latestTag ||
                        (dismissedTag.isBlank() && dismissedVersion == info.latestVersionName))
                _state.update {
                    it.copy(
                        updateInfo = info,
                        isCheckingUpdates = false,
                        showUpdatePrompt = info.isNewer && (!silent || !dismissed),
                        updateMessage = when {
                            silent -> null
                            info.isNewer -> DerbisStrings.forCode(it.languageCode).appUpdateAvailable(info.latestVersionName)
                            else -> DerbisStrings.forCode(it.languageCode).appUpToDate
                        }
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                // A failed check is not recorded, so the next cold start tries again instead of
                // sitting out the interval.
                _state.update {
                    it.copy(
                        isCheckingUpdates = false,
                        updateMessage = if (silent) null else DerbisStrings.forCode(it.languageCode).appUpdateCheckFailed
                    )
                }
            }
        }
    }

    fun dismissUpdatePrompt() {
        _state.value.updateInfo?.let { info ->
            if (info.latestTag.isNotBlank()) preferences.setDismissedUpdateTag(info.latestTag)
            preferences.setDismissedUpdateVersion(info.latestVersionName)
        }
        _state.update { it.copy(showUpdatePrompt = false) }
    }

    fun clearUpdateMessage() {
        _state.update { it.copy(updateMessage = null) }
    }

    fun setAnimationsEnabled(value: Boolean) {
        preferences.setAnimationsEnabled(value)
        val effective = effectiveAnimationsEnabled(value)
        val motionEnabled = effective && _state.value.motionArtworkEnabled
        _state.update {
            it.copy(
                animationsEnabled = effective,
                motionArtwork = if (motionEnabled) it.motionArtwork else null,
                motionArtworkLoading = if (motionEnabled) it.motionArtworkLoading else false,
                artistMotionArtwork = if (motionEnabled) it.artistMotionArtwork else null,
                albumMotionArtwork = if (motionEnabled) it.albumMotionArtwork else null
            )
        }
        if (motionEnabled) {
            _state.value.currentTrack?.let(::refreshMotionArtworkAround)
            refreshPageMotionArtwork()
        } else {
            motionArtworkJob?.cancel()
            motionArtworkRequestKey = null
            motionArtworkPrefetchJob?.cancel()
            cancelPageMotion()
        }
    }

    fun setMotionArtworkEnabled(value: Boolean) {
        // Canvas is a deliberate opt-in. Turning it off clears every resolved loop immediately;
        // turning it on resolves only provider-supplied artwork and always falls back to the cover.
        //
        // This is the only control for animated artwork (Settings -> Interface). The interface
        // snapshot owns the same flag for backup and the startup restore, and it also arms the
        // motion-artwork network policy, so both have to move together or the switch would draw
        // one state while the engine obeys another.
        val interfaceSettings = _state.value.interfaceSettings
        if (interfaceSettings.motionArtworkEnabled != value) {
            val updated = interfaceSettings.copy(motionArtworkEnabled = value)
            preferences.setInterfaceSettings(updated)
            com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.updateEnabled(value)
            _state.update { it.copy(interfaceSettings = updated) }
        }
        _state.update {
            it.copy(
                motionArtworkEnabled = value,
                motionArtwork = if (value) it.motionArtwork else null,
                motionArtworkLoading = value && it.motionArtworkLoading,
                artistMotionArtwork = if (value) it.artistMotionArtwork else null,
                albumMotionArtwork = if (value) it.albumMotionArtwork else null
            )
        }
        viewModelScope.launch { preferences.setMotionArtworkEnabled(value) }
        if (value && _state.value.animationsEnabled) {
            _state.value.currentTrack?.let(::refreshMotionArtworkAround)
            refreshPageMotionArtwork()
        } else {
            motionArtworkJob?.cancel()
            motionArtworkRequestKey = null
            motionArtworkPrefetchJob?.cancel()
            cancelPageMotion()
        }
    }

    fun setDynamicColor(value: Boolean) {
        preferences.setDynamicColor(value)
        _state.update { it.copy(dynamicColor = value) }
    }

    fun refreshSubsonicSummary() {
        // Reading the summary decrypts the stored password, so it never runs on the main thread —
        // this is called from composition.
        viewModelScope.launch {
            _subsonicSummary.value = withContext(Dispatchers.IO) { subsonicSettings.summary() }
        }
    }

    /**
     * Saves a server and switches it on.
     *
     * The password goes straight to the Keystore-backed store and is not copied into any state
     * object, which is why this takes three strings rather than a credentials object the UI could
     * then keep holding.
     */
    fun saveSubsonicServer(serverUrl: String, username: String, password: String) {
        if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                subsonicSettings.save(
                    SubsonicCredentials(
                        serverUrl = serverUrl.trim(),
                        username = username.trim(),
                        password = password
                    ),
                    enabled = true
                )
            }
            _subsonicSummary.value = withContext(Dispatchers.IO) { subsonicSettings.summary() }
            _subsonicTest.value = SubsonicTestState.Idle
        }
    }

    fun clearSubsonicServer() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { subsonicSettings.clear() }
            _subsonicSummary.value = withContext(Dispatchers.IO) { subsonicSettings.summary() }
            _subsonicTest.value = SubsonicTestState.Idle
        }
    }

    fun testSubsonicServer(serverUrl: String, username: String, password: String) {
        if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
            _subsonicTest.value = SubsonicTestState.Failed(SubsonicFailure.IncompleteForm)
            return
        }
        if (_subsonicTest.value is SubsonicTestState.Testing) return
        _subsonicTest.value = SubsonicTestState.Testing
        viewModelScope.launch {
            val result = subsonicClient.ping(
                SubsonicCredentials(serverUrl = serverUrl.trim(), username = username.trim(), password = password)
            )
            _subsonicTest.value = when (result) {
                is SubsonicResult.Ok -> SubsonicTestState.Ok(
                    serverType = result.value.serverType,
                    version = result.value.version
                )
                is SubsonicResult.Failed -> SubsonicTestState.Failed(
                    reason = SubsonicFailure.Rejected,
                    message = result.message
                )
                is SubsonicResult.Unreachable -> SubsonicTestState.Failed(
                    reason = SubsonicFailure.Unreachable,
                    message = result.message
                )
            }
        }
    }

    fun setInterfaceSettings(value: DerbisInterfaceSettings) {
        val normalized = value.normalized()
        val previous = _state.value.interfaceSettings
        preferences.setInterfaceSettings(normalized)
        com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.updateWifiOnly(
            normalized.motionArtworkWifiOnly || normalized.dataSaverEnabled
        )
        com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.updateEnabled(
            normalized.motionArtworkEnabled
        )
        DerbisTypographyController.apply(normalized.fontPreset)
        // The playback tick reads a volatile flag, not a preference, so it is pushed here.
        com.yasuda.derbis.player.LyricStatusLineSettings.update(normalized.statusBarLyrics)
        // Same reason: every artwork URL is rewritten on Coil's decode threads, so the ceiling is
        // a volatile read rather than a preference lookup per image.
        com.yasuda.derbis.data.ArtworkQualityCeiling.update(normalized.artworkQuality)
        _state.update { it.copy(interfaceSettings = normalized) }
        if (!previous.blockAiContent && normalized.blockAiContent &&
            _state.value.currentTrack?.let(AiContentFilter::blocks) == true
        ) {
            pendingResumeJob?.cancel()
            pendingResumeJob = null
            player.pause()
            _state.update {
                it.copy(
                    currentTrack = null,
                    isPlaying = false,
                    isResolving = false,
                    positionMs = 0L,
                    bufferedPositionMs = 0L,
                    durationMs = 0L,
                    playerError = "AI-generated content is blocked by AI Slop."
                )
            }
            updateWidget()
        }
        localLibrarySortFlow.value = normalized.librarySort to normalized.librarySortDirection
        syncReleaseNotificationSetting(previous, normalized)
        if (previous.showResonance && !normalized.showResonance) {
            homeResonanceCommentsJob?.cancel()
            homeResonanceCommentsJob = null
            homeResonanceCommentsRequestIds = emptyList()
            homeResonanceCommentsGeneration.incrementAndGet()
        }
        if (shouldRefreshMotionArtworkOwnership(previous, normalized)) {
            motionArtworkJob?.cancel()
            motionArtworkRequestKey = null
            motionArtworkPrefetchJob?.cancel()
            cancelPageMotion()
            _state.update {
                it.copy(
                    motionArtwork = null,
                    motionArtworkLoading = false,
                    artistMotionArtwork = null,
                    albumMotionArtwork = null
                )
            }
            _state.value.currentTrack?.let(::refreshMotionArtworkAround)
            refreshPageMotionArtwork()
        }
        if (previous.dataSaverEnabled != normalized.dataSaverEnabled) {
            if (normalized.dataSaverEnabled) {
                cancelBackgroundWarmups()
                alternateModePrefetchJob?.cancel()
                chartPrefetchJob?.cancel()
                chartPrefetchJob = null
                chartEnrichJob?.cancel()
                chartMemoryWarmJob?.cancel()
                chartCatalogPrimeJob?.cancel()
                orbitArtworkJob?.cancel()
                officialMetadataPending.clear()
            } else {
                refreshQueuePrefetch()
            }
            SmartOfflineScheduler.schedule(derbisContext, effectiveSmartOfflineSettings(_state.value.smartOfflineSettings))
            if (normalized.dataSaverEnabled && !dataSaverAllowsAutomaticDownload()) {
                viewModelScope.launch(Dispatchers.IO) {
                    SmartOfflineScheduler.cancelSmartDownloads(derbisContext)
                }
            }
        }
        if (previous.enhanceVideoMetadata != normalized.enhanceVideoMetadata) {
            videoMetadataJob?.cancel()
            videoMetadataJob = null
            if (_state.value.exploreSamples.isNotEmpty()) {
                ensureMusicVideosLoaded(force = true)
            }
        }
    }

    private fun syncReleaseNotificationSetting(
        previous: DerbisInterfaceSettings,
        current: DerbisInterfaceSettings
    ) {
        if (previous.releaseNotificationsEnabled == current.releaseNotificationsEnabled) return
        releaseNotificationSettingsJob?.cancel()
        releaseNotificationSettingsJob = viewModelScope.launch(Dispatchers.IO) {
            val followed = followedArtistsStore.loadOrNull() ?: return@launch
            if (_state.value.interfaceSettings.releaseNotificationsEnabled != current.releaseNotificationsEnabled) {
                return@launch
            }
            if (!current.releaseNotificationsEnabled || followed.isEmpty()) {
                ReleaseRadarWorker.cancel(derbisContext)
                return@launch
            }
            followed.forEach { artist ->
                if (!_state.value.interfaceSettings.releaseNotificationsEnabled) return@launch
                followedArtistsStore.clearKnownReleases(artist.key)
            }
            if (_state.value.interfaceSettings.releaseNotificationsEnabled) {
                ReleaseRadarWorker.schedule(derbisContext)
            }
        }
    }

    fun setDownloadSettings(value: DerbisDownloadSettings) {
        val normalized = value.normalized()
        preferences.setDownloadSettings(normalized)
        _state.update { it.copy(downloadSettings = normalized) }
    }

    fun setSmartOfflineSettings(value: DerbisSmartOfflineSettings) {
        val normalized = value.normalized()
        val mutationId = smartOfflineSettingsMutationId.incrementAndGet()
        pendingSmartOfflineSettings = normalized
        _state.update { it.copy(smartOfflineSettings = normalized) }
        viewModelScope.launch(Dispatchers.IO) {
            smartOfflineSettingsMutationMutex.withLock {
                if (mutationId != smartOfflineSettingsMutationId.get()) return@withLock
                val saved = preferences.setSmartOfflineSettings(normalized)
                if (mutationId != smartOfflineSettingsMutationId.get()) return@withLock
                if (!saved) {
                    pendingSmartOfflineSettings = null
                    val persisted = preferences.smartOfflineSettings()
                    _state.update { it.copy(smartOfflineSettings = persisted) }
                    return@withLock
                }
                SmartOfflineScheduler.schedule(derbisContext, effectiveSmartOfflineSettings(normalized))
                if (!normalized.enabled) SmartOfflineScheduler.cancelSmartDownloads(derbisContext)
            }
        }
    }

    fun refreshSmartOffline() {
        SmartOfflineScheduler.refresh(derbisContext, effectiveSmartOfflineSettings(_state.value.smartOfflineSettings))
    }

    private fun effectiveSmartOfflineSettings(value: DerbisSmartOfflineSettings): DerbisSmartOfflineSettings =
        if (_state.value.interfaceSettings.dataSaverEnabled) value.copy(wifiOnly = true) else value

    private fun dataSaverAllowsAutomaticDownload(): Boolean {
        if (!_state.value.interfaceSettings.dataSaverEnabled) return true
        val connectivity = getApplication<Application>().getSystemService(ConnectivityManager::class.java) ?: return false
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun setBackupSettings(value: DerbisBackupSettings) {
        val normalized = value.normalized()
        preferences.setBackupSettings(normalized)
        AutomaticBackupScheduler.schedule(getApplication<Application>().applicationContext, normalized)
        _state.update { it.copy(backupSettings = normalized) }
    }

    fun pauseDownload(taskKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            OfflineExportWorker.pause(getApplication<Application>().applicationContext, taskKey)
        }
    }

    fun resumeDownload(taskKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            OfflineExportWorker.resume(getApplication<Application>().applicationContext, taskKey)
        }
    }

    fun cancelDownload(taskKey: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                OfflineExportWorker.cancel(getApplication<Application>().applicationContext, taskKey)
            }
            handleOfflineExportStopped(taskKey)
        }
    }

    fun createBackup(uri: Uri) {
        viewModelScope.launch {
            if (_state.value.vaultStatus == DerbisVaultStatus.Running) return@launch
            _state.update { it.copy(vaultStatus = DerbisVaultStatus.Running) }
            try {
                val result = backupManager.exportTo(uri)
                _state.update {
                    it.copy(
                        backupMessage = result.message,
                        vaultStatus = DerbisVaultStatus.Completed,
                        lastBackupAtMs = System.currentTimeMillis()
                    )
                }
            } catch (cancelled: CancellationException) {
                _state.update { it.copy(vaultStatus = DerbisVaultStatus.Idle) }
                throw cancelled
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        backupMessage = "Backup non riuscito: ${cleanUserError(error)}",
                        vaultStatus = DerbisVaultStatus.Error
                    )
                }
            }
        }
    }

    fun backupNow() {
        viewModelScope.launch {
            if (_state.value.vaultStatus == DerbisVaultStatus.Running) return@launch
            _state.update { it.copy(vaultStatus = DerbisVaultStatus.Running) }
            try {
                val result = backupManager.exportAutomatic(_state.value.backupSettings.retentionCount)
                _state.update {
                    it.copy(
                        backupMessage = result.message,
                        vaultStatus = DerbisVaultStatus.Completed,
                        lastBackupAtMs = System.currentTimeMillis()
                    )
                }
            } catch (cancelled: CancellationException) {
                _state.update { it.copy(vaultStatus = DerbisVaultStatus.Idle) }
                throw cancelled
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        backupMessage = "Backup non riuscito: ${cleanUserError(error)}",
                        vaultStatus = DerbisVaultStatus.Error
                    )
                }
            }
        }
    }

    fun previewRestore(uri: Uri) {
        viewModelScope.launch {
            try {
                val preview = backupManager.inspect(uri)
                _state.update { it.copy(backupPreview = preview, pendingRestoreUri = uri) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.update { it.copy(backupMessage = "Backup non valido: ${cleanUserError(error)}") }
            }
        }
    }

    fun dismissRestorePreview() {
        _state.update { it.copy(backupPreview = null, pendingRestoreUri = null) }
    }

    fun confirmRestore() {
        val uri = _state.value.pendingRestoreUri ?: return
        val preview = _state.value.backupPreview
        if (preview != null && !preview.compatible) {
            _state.update {
                it.copy(backupMessage = "Backup non compatibile con questa versione di Derbis", backupPreview = null, pendingRestoreUri = null)
            }
            return
        }
        viewModelScope.launch {
            if (_state.value.vaultStatus == DerbisVaultStatus.Running) return@launch
            _state.update { it.copy(vaultStatus = DerbisVaultStatus.Running, backupPreview = null, pendingRestoreUri = null) }
            try {
                val result = backupManager.restoreFrom(uri)
                refreshAfterRestore()
                _state.update {
                    it.copy(
                        backupMessage = result.message,
                        vaultStatus = DerbisVaultStatus.Completed
                    )
                }
            } catch (cancelled: CancellationException) {
                _state.update { it.copy(vaultStatus = DerbisVaultStatus.Idle) }
                throw cancelled
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        backupMessage = "Ripristino non riuscito: ${cleanUserError(error)}",
                        vaultStatus = DerbisVaultStatus.Error
                    )
                }
            }
        }
    }

    fun clearBackupMessage() {
        _state.update { it.copy(backupMessage = null) }
    }

    fun setBackupLocation(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val newUri = uri.toString()
                val previous = preferences.backupTreeUri().takeIf { it.isNotBlank() }
                resolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                try {
                    preferences.persistBackupTreeUri(newUri)
                } catch (persistError: Throwable) {
                    if (persistError is CancellationException) throw persistError
                    if (previous != newUri) {
                        runCatching {
                            resolver.releasePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        }.onFailure { releaseError ->
                            if (releaseError is CancellationException) throw releaseError
                            Timber.w(releaseError, "Unable to release backup location permission after persistence failure")
                        }
                    }
                    _state.update { it.copy(backupMessage = "Posizione backup non disponibile") }
                    return@launch
                }
                _state.update { it.copy(backupLocationUri = newUri) }
                if (previous != null && previous != newUri) {
                    runCatching {
                        resolver.releasePersistableUriPermission(
                            Uri.parse(previous),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                    }.onFailure { releaseError ->
                        if (releaseError is CancellationException) throw releaseError
                        Timber.w(releaseError, "Unable to release previous backup location permission")
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.update { it.copy(backupMessage = "Posizione backup non disponibile") }
            }
        }
    }

    fun clearBackupLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = _state.value.backupLocationUri ?: return@launch
            try {
                val resolver = getApplication<Application>().contentResolver
                try {
                    resolver.releasePersistableUriPermission(
                        Uri.parse(raw),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                } catch (releaseError: Throwable) {
                    if (releaseError is CancellationException) throw releaseError
                    Timber.w(releaseError, "Unable to release backup location permission")
                }
                preferences.setBackupTreeUri("")
                _state.update { it.copy(backupLocationUri = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                Timber.w(error, "Unable to clear backup location")
            }
        }
    }

    fun setPreUpdateBackupFailed(value: Boolean) {
        _state.update { it.copy(preUpdateBackupFailed = value) }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private var playbackDiagnosticsReader: com.yasuda.derbis.player.PlaybackDiagnosticsReader? = null

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    internal suspend fun capturePlaybackDiagnostics(): com.yasuda.derbis.player.PlaybackDiagnosticSnapshot {
        val reader = playbackDiagnosticsReader
            ?: com.yasuda.derbis.player.PlaybackDiagnosticsReader(getApplication<Application>().applicationContext)
                .also { playbackDiagnosticsReader = it }
        val snapshot = _state.value
        val track = snapshot.currentTrack
        val activeStrategy = track?.let { resolver.activeStrategyFor(it, snapshot.isVideoMode) }.orEmpty()
        return reader.capture(track, activeStrategy)
    }

    fun refreshPlaybackDiagnostics(): String {
        val diagnostics = listOf(
            resolver.playbackDiagnostics(),
            providerRouter.diagnostics(),
            beatGridDiagnostics(),
            com.yasuda.derbis.ui.components.backdrop.DerbisGlassSafety.describe()
        ).filter { it.isNotBlank() }.joinToString("\n")
        _state.update { it.copy(playbackDiagnostics = diagnostics) }
        return diagnostics
    }

    /** What the beat analyser has managed to measure, so the player visuals are explainable. */
    private fun beatGridDiagnostics(): String = runCatching {
        val analysed = com.yasuda.derbis.data.DerbisBeatGridStore(getApplication()).analysedCount()
        buildString {
            appendLine("beat grids analysed on this device: $analysed")
            val current = _state.value.currentTrack
            if (current != null) {
                val grid = com.yasuda.derbis.data.DerbisBeatGridStore(getApplication()).gridFor(current.id)
                appendLine(
                    "current track grid: " + (grid?.let { g ->
                        "bpm=${g.validBpm?.let { "%.1f".format(it) } ?: "?"} confidence=${"%.2f".format(g.confidence)}"
                    } ?: "not analysed yet")
                )
            }
        }
    }.getOrDefault("")

    private suspend fun refreshAfterRestore() {
        val snapshot = withContext(Dispatchers.IO) { preferences.snapshot() }
        val favorites = withContext(Dispatchers.IO) { favoritesStore.load() }
        val favoriteTimestamps = withContext(Dispatchers.IO) { favoritesStore.loadTimestampsSuspending() }
        val playlists = playlistStore.loadAll()
        val playlistTags = playlistStore.allTags()
        val followed = followedArtistsStore.load()
        applyFollowedArtists(followed)
        applyExcludedArtists(excludedArtistsStore.load())
        pendingSeekMs = snapshot.lastPositionMs.coerceAtLeast(0L)
        val restoredTrack = snapshot.lastTrack?.copy(streamUrl = "", videoStreamUrl = "")
        val restoredAnimationsEnabled = effectiveAnimationsEnabled(snapshot.animationsEnabled)
        motionArtworkJob?.cancel()
        motionArtworkRequestKey = null
        motionArtworkPrefetchJob?.cancel()
        com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.updateWifiOnly(
            snapshot.interfaceSettings.motionArtworkWifiOnly || snapshot.interfaceSettings.dataSaverEnabled
        )
        com.yasuda.derbis.feature.motion.MotionArtworkNetworkPolicy.updateEnabled(
            snapshot.interfaceSettings.motionArtworkEnabled
        )
        _state.update {
            it.copy(
                favorites = favorites,
                favoriteIds = favorites.map { track -> track.id }.toSet(),
                favoriteTimestamps = favoriteTimestamps,
                playlists = playlists,
                playlistTags = playlistTags,
                recentSearches = snapshot.recentSearches,
                personalOrbitTracks = snapshot.personalOrbitTracks,
                userName = snapshot.userName,
                languageCode = snapshot.languageCode,
                animationsEnabled = restoredAnimationsEnabled,
                motionArtworkEnabled = snapshot.motionArtworkEnabled,
                motionArtwork = null,
                motionArtworkLoading = false,
                dynamicColor = snapshot.dynamicColor,
                sponsorBlockEnabled = snapshot.sponsorBlock,
                skipSilence = snapshot.skipSilence,
                audioQuality = snapshot.audioQuality,
                highQualityAudioMode = snapshot.highQualityAudioMode,
                audioNormalization = snapshot.audioNormalization,
                audioSettings = snapshot.audioSettings,
                playbackSpeed = snapshot.audioSettings.playbackSpeed,
                lyricsTranslationEnabled = snapshot.lyricsTranslationEnabled,
                themePreset = snapshot.themePreset,
                themeAccent = snapshot.themeAccent,
                interfaceSettings = snapshot.interfaceSettings,
                downloadSettings = snapshot.downloadSettings,
                backupSettings = snapshot.backupSettings,
                showOnboarding = !snapshot.onboarded,
                currentTrack = restoredTrack ?: it.currentTrack,
                positionMs = if (restoredTrack != null) pendingSeekMs else it.positionMs,
                durationMs = restoredTrack?.durationMs ?: it.durationMs,
                playbackDiagnostics = resolver.playbackDiagnostics()
            )
        }
        localLibrarySortFlow.value =
            snapshot.interfaceSettings.librarySort to snapshot.interfaceSettings.librarySortDirection
        DerbisTypographyController.apply(snapshot.interfaceSettings.fontPreset)
        // A backup restore is the other way this value changes without the settings screen.
        com.yasuda.derbis.player.LyricStatusLineSettings.update(snapshot.interfaceSettings.statusBarLyrics)
        applyLanguageContent(snapshot.languageCode, refreshRemote = true)
        player.setSkipSilence(snapshot.skipSilence)
        player.setPremiumAudioSettings(snapshot.audioSettings, snapshot.audioNormalization)
        player.setPlayback(snapshot.audioSettings.playbackSpeed, snapshot.audioSettings.pitch)
        resolver.setAudioQuality(snapshot.audioQuality)
        resolver.setHighQualityAudioMode(snapshot.highQualityAudioMode)
        withContext(Dispatchers.IO) {
            queueEngine.restore(
                fallbackTracks = emptyList(),
                fallbackIndex = -1,
                fallbackPositionMs = 0L,
                fallbackRadioEnabled = snapshot.endlessListeningEnabled
            )
            queueEngine.setRadioEnabled(snapshot.endlessListeningEnabled)
        }
        if (snapshot.motionArtworkEnabled && restoredAnimationsEnabled) {
            _state.value.currentTrack?.let(::refreshMotionArtworkAround)
            refreshPageMotionArtwork()
        }
        withContext(Dispatchers.IO) {
            if (snapshot.interfaceSettings.releaseNotificationsEnabled && followed.isNotEmpty()) {
                followed.forEach { followedArtistsStore.clearKnownReleases(it.key) }
                ReleaseRadarWorker.schedule(derbisContext)
            } else {
                ReleaseRadarWorker.cancel(derbisContext)
            }
        }
        refreshForgottenFavorites()
    }

    fun setLanguage(code: String) {
        val normalizedLanguage = DerbisLanguageCatalog.normalize(code)
        if (normalizedLanguage == _state.value.languageCode) return
        preferences.setLanguageCode(normalizedLanguage)
        applyLanguageContent(normalizedLanguage, refreshRemote = true)
        _state.value.artistProfile?.takeIf { _state.value.showArtist }?.let(::startArtistLore)
        _state.value.currentTrack?.let { track ->
            fetchLyrics(track)
            prefetchLyricsAround(track)
        }
    }

    private fun applyLanguageContent(languageCode: String, refreshRemote: Boolean) {
        NewPipeRuntime.setLanguage(languageCode)
        searchEngine.reset()
        pendingHomeSectionsSnapshot.set(null)
        deferredHomeArtistsSnapshot.set(null)
        homeArtistsFingerprint = ""
        homeArtistsJob?.cancel()
        val selectedChartRegion = ChartsCatalog.regions
            .firstOrNull { it.id == _state.value.selectedChartId }
            ?: ChartsCatalog.defaultRegionForLanguage(languageCode)
        val localizedMoods = moodEngine.moodsForLanguage(languageCode)
        val selectedMood = localizedMoods.firstOrNull { it.id == _state.value.selectedMood?.id } ?: localizedMoods.firstOrNull()
        val homeSections = DerbisStartupCatalog.repairHomeSections(
            preferences.loadHomeSections(languageCode).ifEmpty { DerbisStartupCatalog.homeSections(languageCode) },
            languageCode
        )
        val homeTracks = homeSections.flatMap { it.tracks }.distinctBy { it.id }
        val chartTracks = DerbisStartupCatalog.repairTracks(
            preferences.loadChartTracks(languageCode, selectedChartRegion.id),
            languageCode
        )
        val chartCacheKey = chartsCacheKey(languageCode, selectedChartRegion.id)
        if (chartTracks.isEmpty()) {
            chartsByRegion.remove(chartCacheKey)
            chartsFreshAt.remove(chartCacheKey)
        } else {
            chartsByRegion[chartCacheKey] = chartTracks
        }
        val cachedOrbit = DerbisStartupCatalog.repairTracks(preferences.loadPersonalOrbitTracks(languageCode), languageCode)
        val seed = mergeTracks(cachedOrbit + _state.value.recentSearches + _state.value.favorites, homeTracks + chartTracks)
        val orbit = DerbisPersonalOrbit.build(
            currentTrack = _state.value.currentTrack,
            recentSearches = _state.value.recentSearches,
            favorites = _state.value.favorites,
            tracks = seed,
            homeSections = homeSections,
            charts = chartTracks,
            cachedOrbit = cachedOrbit,
            limit = DerbisPersonalOrbit.DISPLAY_LIMIT,
            languageCode = languageCode,
            discoveries = smartOrbitDiscoveries,
            excluded = smartOrbitExclusion()
        )
        val allTracks = mergeTracks(orbit + _state.value.recentSearches + _state.value.favorites, homeTracks + chartTracks)
        val recommendationState = _state.value.copy(
            languageCode = languageCode,
            selectedMood = selectedMood,
            homeSections = homeSections,
            charts = chartTracks,
            personalOrbitTracks = orbit,
            tracks = allTracks
        )
        val localizedSnapshot = homeSnapshotCache.load(languageCode)
        val localizedCachedArtists = localizedSnapshot?.homeArtists
            .orEmpty()
            .filter { artist ->
                artist.name.isNotBlank() &&
                    artist.browseId.isNotBlank() &&
                    artist.thumbnailUrl.isNotBlank() &&
                    artist.officialArtwork
            }
            .distinctBy { it.browseId.lowercase() }
            .take(HOME_ARTIST_SHELF_SIZE)
        val localAlbums = instantAlbumRecommendations(recommendationState, HOME_ALBUM_RECOMMENDATION_LIMIT)
        val instantAlbums = rankAlbumRecommendations(
            remote = preferences.loadHomeAlbums(languageCode),
            instant = localAlbums,
            state = recommendationState,
            limit = HOME_ALBUM_RECOMMENDATION_LIMIT
        ).ifEmpty { localAlbums }
        exploreCache.clear()
        exploreJob?.cancel()
        exploreJob = null
        exploreCategoriesJob?.cancel()
        exploreCategoriesJob = null
        exploreDiscoveryPersistJob?.cancel()
        exploreDiscoveryPersistJob = null
        exploreArtworkWarmupJob?.cancel()
        exploreArtworkWarmupJob = null
        exploreArtworkWarmupLanguage = ""
        exploreArtworkWarmupAttempts.clear()
        val exploreSnapshot = preferences.loadExploreDiscovery(languageCode)
        exploreCategoriesLoadedLanguage = if (exploreSnapshot != null) languageCode else ""
        exploreCategoriesCachedAtMs = exploreSnapshot?.savedAtMs ?: 0L
        exploreCategoryArtworkRequests.clear()
        musicVideosJob?.cancel()
        musicVideosJob = null
        musicVideosLoadedLanguage = ""
        _state.update {
            it.copy(
                languageCode = languageCode,
                quickPickSeeds = DerbisStartupCatalog.quickPickSeeds(languageCode),
                moods = localizedMoods,
                tastes = moodEngine.tastesForLanguage(languageCode),
                selectedMood = selectedMood,
                selectedChartId = selectedChartRegion.id,
                homeSections = homeSections,
                homeAlbums = instantAlbums,
                homeArtists = localizedCachedArtists,
                homeResonanceTracks = localizedSnapshot?.resonanceTracks.orEmpty(),
                homeResonanceUpdatedAt = localizedSnapshot?.resonanceUpdatedAt ?: 0L,
                homeResonanceComments = localizedSnapshot?.resonanceComments.orEmpty(),
                homeArtistsLoading = HomeOfflinePolicy.remoteLoading(
                    localizedCachedArtists.isEmpty() && refreshRemote,
                    it.isDeviceOffline
                ),
                homeAlbumsLoading = HomeOfflinePolicy.remoteLoading(
                    instantAlbums.isEmpty() && refreshRemote,
                    it.isDeviceOffline
                ),
                isLoadingHome = HomeOfflinePolicy.remoteLoading(
                    refreshRemote && homeSections.isEmpty() && allTracks.isEmpty(),
                    it.isDeviceOffline
                ),
                homeError = null,
                charts = chartTracks,
                personalOrbitTracks = orbit,
                tracks = allTracks,
                searchResults = emptyList(),
                searchSuggestions = emptyList(),
                searchData = SearchResults(),
                searchError = null,
                isSearching = false,
                isLoadingCharts = HomeOfflinePolicy.remoteLoading(
                    refreshRemote && chartTracks.isEmpty(),
                    it.isDeviceOffline
                ),
                exploreZoneId = null,
                exploreCategoryParams = null,
                exploreCategories = exploreSnapshot?.categories.orEmpty(),
                exploreCategoryArtwork = exploreSnapshot?.artwork.orEmpty(),
                isExploreCategoriesLoading = false,
                isExploreLoading = false,
                exploreTracks = emptyList()
            )
        }
        val hasPlaybackHistory = _state.value.recentSearches.isNotEmpty() || _state.value.currentTrack != null
        warmPersistentOrbit(orbit, DerbisPersonalOrbit.DISPLAY_LIMIT, persist = hasPlaybackHistory)
        refreshMissingOfficialOrbitArtwork(orbit)
        persistHomeSnapshot()
        if (refreshRemote) {
            loadHomeFeed()
            loadCharts(selectedChartRegion.id)
        }
        warmChartRegionMemoryCache()
    }

    fun restartOnboarding() {
        _state.update { it.copy(showSettings = false, showOnboarding = true) }
    }

    fun playAll(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        leaveLiveRadioQueue()
        val endlessEnabled = preferences.isEndlessListeningEnabled()
        queueEngine.replace(tracks, 0, keepPlaybackModes = true, radioEnabled = endlessEnabled)
        restartExplicitTrackAtBeginning()
        radioJob?.cancel()
        if (endlessEnabled) {
            beginRadioSession()
            if (tracks.size <= 1) ensureRadioTail(force = true)
        } else {
            radioSession.set(null)
        }
        queueIndex = 0
        startResolve(tracks.first())
    }

    private suspend fun refreshLocalQueueAvailability(tracks: List<Track>) {
        val localUris = tracks.mapNotNullTo(LinkedHashSet()) { track ->
            track.streamUrl.takeIf { it.startsWith("content://", ignoreCase = true) }
        }
        if (localUris.isEmpty()) {
            if (_state.value.queueUnavailableUris.isNotEmpty()) {
                _state.update { it.copy(queueUnavailableUris = emptySet()) }
            }
            return
        }
        val unavailable = withContext(Dispatchers.IO) {
            runCatching { localLibrary.unavailableContentUris(localUris) }.getOrDefault(emptySet())
        }
        if (unavailable != _state.value.queueUnavailableUris) {
            _state.update { it.copy(queueUnavailableUris = unavailable) }
        }
    }

    private fun observeQueueSpaces() {
        viewModelScope.launch {
            queueEngine.spaces.collect { spaces -> _state.update { it.copy(queueSpaces = spaces) } }
        }
    }

    private fun observeLocalLibrary() {
        viewModelScope.launch {
            localLibrary.status.collect { status ->
                _state.update { current ->
                    current.copy(
                        localLibrary = current.localLibrary.copy(
                            permissionGranted = status.permissionGranted,
                            scanning = status.scanning,
                            lastScanAt = status.lastScanAt,
                            excludedFolders = status.excludedFolders,
                            message = localScanMessage(status)
                        )
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(localLibrary.availableMedia, localLibrarySortFlow) { rows, sort -> rows to sort }
                .collectLatest { (rows, sort) ->
                    val catalog = withContext(Dispatchers.Default) {
                        buildLocalLibraryCatalog(rows, sort.first, sort.second)
                    }
                    _state.update { it.copy(localLibrary = it.localLibrary.copy(catalog = catalog)) }
                }
        }
        viewModelScope.launch {
            localLibrary.availableMedia
                .map { rows ->
                    rows.mapTo(HashSet()) { row -> row.derbisTrackId.ifEmpty { LOCAL_MEDIA_TRACK_ID_PREFIX + row.identityKey } }
                }
                .flowOn(Dispatchers.Default)
                .combine(localLibrary.status) { localIds, status -> localIds.takeIf { status.completedIdle() } }
                .filterNotNull()
                .distinctUntilChanged()
                .collect(::pruneMissingLocalSpeedDialPins)
        }
    }

    private fun LocalLibraryStatus.completedIdle(): Boolean {
        val result = lastResult ?: return false
        return permissionGranted && !scanning && lastScanAt > 0L && !result.failed && !result.permissionDenied
    }

    private fun localScanMessage(status: LocalLibraryStatus): String {
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        if (status.scanning) return strings.localScanning
        val result = status.lastResult ?: return ""
        return when {
            result.permissionDenied -> strings.localPermissionRequired
            result.failed -> strings.localScanFailed
            result.skippedUnchanged -> strings.localScanUpToDate
            else -> strings.formatLocalScanSummary(
                result.added,
                result.updated + result.moved,
                result.missing + result.removed
            )
        }
    }

    fun requestLocalLibraryScan(mode: LocalScanMode, force: Boolean = false) {
        localLibrary.requestScan(mode, force)
    }

    fun saveLocalAudioTags(
        identityKey: String,
        edits: com.yasuda.derbis.data.locallibrary.LocalTagEdits,
        onResult: (com.yasuda.derbis.data.locallibrary.LocalTagWriteResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = localLibrary.saveTags(identityKey, edits)
            if (result is com.yasuda.derbis.data.locallibrary.LocalTagWriteResult.Success) {
                applyEditedLocalMedia(result.media.toLocalTrack())
            }
            onResult(result)
        }
    }

    fun loadLocalEmbeddedLyrics(identityKey: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            onResult(localLibrary.embeddedLyrics(identityKey))
        }
    }

    private fun applyEditedLocalMedia(edited: Track) {
        fun Track.withLocalEdit(): Track = if (streamUrl != edited.streamUrl) {
            this
        } else {
            copy(
                title = edited.title,
                artist = edited.artist,
                album = edited.album,
                thumbnailUrl = edited.thumbnailUrl,
                largeThumbnailUrl = edited.largeThumbnailUrl,
                year = edited.year,
                albumArtist = edited.albumArtist,
                trackNumber = edited.trackNumber,
                discNumber = edited.discNumber
            )
        }
        val snapshot = _state.value
        val affectsPlayback = snapshot.currentTrack?.streamUrl == edited.streamUrl ||
            snapshot.queue.any { it.streamUrl == edited.streamUrl }
        if (!affectsPlayback) return
        _state.update { current ->
            current.copy(
                currentTrack = current.currentTrack?.withLocalEdit(),
                queue = current.queue.map { it.withLocalEdit() }
            )
        }
        queueEngine.updateTrackMetadata(edited)
        PlaybackService.publishTrackMetadata(edited)
        if (snapshot.currentTrack?.streamUrl == edited.streamUrl) updateWidget()
    }

    fun refreshLocalLibraryAccess() {
        if (localLibrary.refreshPermission()) localLibrary.requestScan(LocalScanMode.Quick)
    }

    fun setLocalFolderExcluded(folderKey: String, excluded: Boolean) {
        localLibrary.setFolderExcluded(folderKey, excluded)
    }

    fun playLocalTracks(tracks: List<Track>, track: Track) {
        if (tracks.isEmpty()) return
        if (_state.value.isVideoMode) _state.update { it.copy(isVideoMode = false) }
        playFrom(tracks, track)
    }

    fun switchQueueSpace(spaceId: String) {
        if (spaceId.isBlank() || spaceId == _state.value.activeQueueSpaceId) return
        if (_state.value.jam.isActive) {
            jamController.rejectGuestLocalMutation()
            return
        }
        queueSpaceJob?.cancel()
        queueSpaceJob = viewModelScope.launch { performQueueSpaceSwitch(spaceId) }
    }

    private suspend fun performQueueSpaceSwitch(spaceId: String) {
        leaveLiveRadioQueue()
        val wasPlaying = _state.value.isPlaying
        val outgoingPositionMs = _state.value.currentTrack?.let { player.positionMs.coerceAtLeast(0L) }
        _state.update { it.copy(queueSwitching = true) }
        val loaded = try {
            playJob?.cancel()
            playbackGeneration.begin("")
            streamTransitionId++
            cancelResolutionSideJobs()
            player.pause()
            withContext(Dispatchers.IO) { queueEngine.switchSpace(spaceId, outgoingPositionMs) }
        } finally {
            _state.update { it.copy(queueSwitching = false) }
        }
        if (loaded == null || loaded.spaceId != spaceId) {
            if (wasPlaying) play()
            return
        }
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        val name = queueSpaceDisplayName(_state.value.queueSpaces.firstOrNull { it.id == spaceId }, strings)
        loopCurrentQueueOnCompletion = loaded.tracks.size > 1
        queueIndex = loaded.currentIndex
        _state.update { it.copy(offlineExportMessage = strings.formatQueueSpaceSwitched(name)) }
        val target = loaded.currentTrack
        if (target == null) {
            player.stop()
            pendingSeekMs = 0L
            _state.update {
                it.copy(
                    currentTrack = null,
                    isPlaying = false,
                    isResolving = false,
                    positionMs = 0L,
                    bufferedPositionMs = 0L,
                    durationMs = 0L,
                    motionArtwork = null,
                    motionArtworkLoading = false,
                    playerError = null
                )
            }
            updateWidget()
            return
        }
        pendingSeekMs = loaded.positionMs
        startResolve(target, startPaused = !wasPlaying)
    }

    fun createQueueSpace(name: String, seedWithCurrentQueue: Boolean = false) {
        val tracks = if (seedWithCurrentQueue) _state.value.queue else emptyList()
        viewModelScope.launch { queueEngine.createSpace(name, tracks) }
    }

    fun renameQueueSpace(spaceId: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { queueEngine.renameSpace(spaceId, name) }
    }

    fun duplicateQueueSpace(spaceId: String) {
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        val source = _state.value.queueSpaces.firstOrNull { it.id == spaceId }
        val name = duplicatedQueueSpaceName(queueSpaceDisplayName(source, strings))
        viewModelScope.launch { queueEngine.duplicateSpace(spaceId, name) }
    }

    fun clearQueueSpace(spaceId: String) {
        if (spaceId == _state.value.activeQueueSpaceId) {
            closePlayer()
            return
        }
        viewModelScope.launch { queueEngine.clearSpace(spaceId) }
    }

    fun deleteQueueSpace(spaceId: String) {
        val spaces = _state.value.queueSpaces
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        if (spaces.size <= 1) {
            _state.update { it.copy(offlineExportMessage = strings.queueSpaceDeleteLast) }
            return
        }
        if (spaceId != _state.value.activeQueueSpaceId) {
            viewModelScope.launch { queueEngine.deleteSpace(spaceId) }
            return
        }
        queueSpaceJob?.cancel()
        queueSpaceJob = viewModelScope.launch {
            val fallback = spaces.firstOrNull { it.id != spaceId } ?: return@launch
            performQueueSpaceSwitch(fallback.id)
            if (queueEngine.state.value.spaceId == spaceId) return@launch
            queueEngine.deleteSpace(spaceId)
        }
    }

    fun addTracksToQueueSpace(spaceId: String, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        if (spaceId == _state.value.activeQueueSpaceId) {
            addTracksToQueue(tracks)
            return
        }
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        val name = queueSpaceDisplayName(_state.value.queueSpaces.firstOrNull { it.id == spaceId }, strings)
        viewModelScope.launch {
            if (queueEngine.appendToSpace(spaceId, tracks)) {
                _state.update {
                    it.copy(offlineExportMessage = "$name: ${strings.formatTrackCount(tracks.size)}")
                }
            }
        }
    }

    fun prepareQueueSpacePlaylist(spaceId: String) {
        if (spaceId.isBlank()) return
        queuePlaylistExportJob?.cancel()
        queuePlaylistExportGeneration += 1L
        val requestGeneration = queuePlaylistExportGeneration
        _state.update {
            it.copy(queuePlaylistLoadingSpaceId = spaceId, queuePlaylistDraft = null)
        }
        queuePlaylistExportJob = viewModelScope.launch {
            val export = loadQueueSpacePlaylist(spaceId)
            if (requestGeneration != queuePlaylistExportGeneration) return@launch
            val strings = DerbisStrings.forCode(_state.value.languageCode)
            _state.update { current ->
                when {
                    export == null -> current.copy(
                        queuePlaylistLoadingSpaceId = null,
                        offlineExportMessage = strings.mixLabSaveFailed
                    )
                    export.tracks.isEmpty() -> current.copy(
                        queuePlaylistLoadingSpaceId = null,
                        offlineExportMessage = strings.queueEmpty
                    )
                    else -> current.copy(
                        queuePlaylistLoadingSpaceId = null,
                        queuePlaylistDraft = QueuePlaylistDraft(spaceId, export.tracks),
                        offlineExportMessage = if (export.skippedCount > 0) {
                            "${strings.formatTrackCount(export.skippedCount)} · ${strings.localFileUnavailable}"
                        } else {
                            current.offlineExportMessage
                        }
                    )
                }
            }
        }
    }

    fun dismissQueuePlaylistDraft() {
        _state.update { it.copy(queuePlaylistDraft = null) }
    }

    private suspend fun loadQueueSpacePlaylist(spaceId: String): QueuePlaylistExport? {
        val tracks = withContext(Dispatchers.IO) { queueEngine.tracksForSpace(spaceId) }
            ?: return null
        return prepareQueuePlaylistExport(tracks)
    }

    private fun isUnavailableLocalTrack(track: Track): Boolean =
        track.streamUrl.startsWith("content://", ignoreCase = true) &&
            track.streamUrl in _state.value.queueUnavailableUris

    private fun personalCollectionPlaybackError(): String {
        val code = _state.value.languageCode
        return if (hasInternetCapableNetwork()) {
            DerbisStrings.forCode(code).localFileUnavailable
        } else {
            com.yasuda.derbis.ui.i18n.DerbisPersonalCollectionCatalog.forCode(code)
                .error(com.yasuda.derbis.data.collections.CollectionSyncError.Offline)
        }
    }

    private fun skipUnavailableCollectionTrack(track: Track) {
        if (_state.value.currentTrack?.id != track.id) return
        val now = android.os.SystemClock.elapsedRealtime()
        while (collectionSkipTimestamps.isNotEmpty() && now - collectionSkipTimestamps.first() > COLLECTION_SKIP_WINDOW_MS) {
            collectionSkipTimestamps.removeFirst()
        }
        val queueSize = queueEngine.state.value.tracks.size
        if (queueSize <= 1 || collectionSkipTimestamps.size >= (queueSize - 1).coerceAtMost(MAX_UNAVAILABLE_LOCAL_SKIPS)) return
        collectionSkipTimestamps.addLast(now)
        nextLocal()
    }

    private fun handleUnavailableLocalTrack(track: Track) {
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        localLibrary.requestScan(LocalScanMode.Quick, force = true)
        val queueSize = queueEngine.state.value.tracks.size
        val canSkip = queueSize > 1 &&
            consecutiveUnavailableLocalSkips < queueSize.coerceAtMost(MAX_UNAVAILABLE_LOCAL_SKIPS)
        _state.update {
            it.copy(
                isResolving = false,
                isPlaying = false,
                currentTrack = track.copy(streamUrl = ""),
                playerError = strings.localFileUnavailable
            )
        }
        if (canSkip) {
            consecutiveUnavailableLocalSkips++
            nextLocal()
        } else {
            consecutiveUnavailableLocalSkips = 0
            player.stop()
        }
    }

    fun addToQueue(track: Track) {
        if (routeJamAction(JamAction.AddTrack(toJamTrack(track)))) return
        // Queue folders are no longer an interaction path: additions always belong to the active
        // Now Playing queue, including for users who still have legacy saved queue spaces.
        addToQueueLocal(track)
    }

    fun dismissQueueDestinationPicker() {
        if (_state.value.pendingQueueAddTracks.isEmpty()) return
        _state.update { it.copy(pendingQueueAddTracks = emptyList()) }
    }

    fun addPendingTrackToQueueSpace(spaceId: String) {
        val pending = _state.value.pendingQueueAddTracks
        if (pending.isEmpty()) return
        _state.update { it.copy(pendingQueueAddTracks = emptyList()) }
        if (spaceId == _state.value.activeQueueSpaceId) {
            pending.forEach(::addToQueueLocal)
            return
        }
        addTracksToQueueSpace(spaceId, pending)
    }

    private fun addToQueueLocal(track: Track) {
        val preserved = liveRadioQueueSnapshot
        if (preserved != null) {
            val updatedTracks = queueTracksAfterAddLast(preserved.tracks, listOf(track))
            liveRadioQueueSnapshot = preserved.copy(
                tracks = updatedTracks,
                generation = preserved.generation + 1L
            )
        } else {
            queueEngine.addLast(track)
            refreshQueuePrefetch()
        }
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        _state.update { it.copy(offlineExportMessage = "${strings.addToQueue}: ${track.title}") }
    }

    fun addTracksToQueue(tracks: List<Track>) {
        val cleanTracks = tracks.distinctBy { it.id.ifBlank { "${it.title}|${it.artist}" } }
        if (cleanTracks.isEmpty()) return
        if (_state.value.jam.isActive) {
            val jam = _state.value.jam
            when {
                cleanTracks.size == 1 -> routeJamAction(JamAction.AddTrack(toJamTrack(cleanTracks.first())))
                jam.supportsBatchAddTracks -> routeJamAction(JamAction.AddTracks(cleanTracks.map(::toJamTrack)))
                else -> {
                    jamController.rejectGuestLocalMutation()
                    val strings = DerbisStrings.forCode(_state.value.languageCode)
                    _state.update { it.copy(offlineExportMessage = strings.jamNotAuthorized) }
                }
            }
            return
        }
        val preserved = liveRadioQueueSnapshot
        if (preserved != null) {
            val updatedTracks = queueTracksAfterAddLast(preserved.tracks, cleanTracks)
            liveRadioQueueSnapshot = preserved.copy(
                tracks = updatedTracks,
                generation = preserved.generation + 1L
            )
        } else {
            queueEngine.addLast(cleanTracks)
            refreshQueuePrefetch()
        }
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        _state.update {
            it.copy(offlineExportMessage = "${strings.addToQueue}: ${strings.formatTrackCount(cleanTracks.size)}")
        }
    }

    fun setPlaylistCover(playlistId: String, source: Uri, crop: PlaylistCoverCrop) {
        viewModelScope.launch {
            try {
                playlistStore.setCustomCover(playlistId, source, crop)
                loadPlaylists()
                refreshOpenPlaylist(playlistId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Playlist cover update failed")
                val message = DerbisStrings.forCode(_state.value.languageCode).playlistProCopy().coverUpdateFailed
                _state.update { it.copy(offlineExportMessage = message) }
            }
        }
    }

    fun resetPlaylistCover(playlistId: String) {
        viewModelScope.launch {
            try {
                playlistStore.resetCover(playlistId)
                loadPlaylists()
                refreshOpenPlaylist(playlistId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Playlist cover reset failed")
                val message = DerbisStrings.forCode(_state.value.languageCode).playlistProCopy().coverUpdateFailed
                _state.update { it.copy(offlineExportMessage = message) }
            }
        }
    }

    fun playTracksNext(tracks: List<Track>) {
        val cleanTracks = tracks.distinctBy { it.id.ifBlank { "${it.title}|${it.artist}" } }
        if (cleanTracks.isEmpty()) return
        if (_state.value.jam.isActive) {
            routeJamAction(JamAction.PlayNextTracks(cleanTracks.map(::toJamTrack)))
            return
        }
        if (!playNextInPreservedLiveRadioQueue(cleanTracks)) {
            queueEngine.playNext(cleanTracks)
            refreshQueuePrefetch()
        }
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        _state.update {
            it.copy(offlineExportMessage = "${strings.playNext}: ${strings.formatTrackCount(cleanTracks.size)}")
        }
    }

    fun playNext(track: Track) {
        if (_state.value.jam.isActive) {
            routeJamAction(JamAction.PlayNextTracks(listOf(toJamTrack(track))))
            return
        }
        if (!playNextInPreservedLiveRadioQueue(listOf(track))) {
            queueEngine.playNext(track)
            refreshQueuePrefetch()
        }
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        _state.update { it.copy(offlineExportMessage = "${strings.playNext}: ${track.title}") }
    }

    private fun playNextInPreservedLiveRadioQueue(additions: List<Track>): Boolean {
        val preserved = liveRadioQueueSnapshot ?: return false
        val mutation = queueAfterPlayNextIntent(
            current = preserved.tracks,
            currentIndex = preserved.currentIndex,
            pendingIdentities = liveRadioPlayNextPendingIdentities,
            additions = additions
        )
        liveRadioPlayNextPendingIdentities = mutation.pendingIdentities
        liveRadioQueueSnapshot = preserved.copy(
            tracks = mutation.tracks,
            currentIndex = mutation.currentIndex,
            generation = preserved.generation + 1L
        )
        return true
    }

    fun removeFromQueue(index: Int) {
        val track = _state.value.queue.getOrNull(index) ?: return
        if (routeJamAction(JamAction.RemoveTrack(track.id))) return
        removeFromQueueLocal(index)
    }

    fun removeFromQueue(track: Track, expectedSpaceId: String) {
        if (routeJamAction(JamAction.RemoveTrack(track.id))) return
        val snapshot = queueEngine.remove(expectedSpaceId, track) ?: return
        if (snapshot.tracks.isEmpty()) {
            closePlayer()
        } else {
            refreshQueuePrefetch()
        }
        refreshSmartOrbit()
    }

    fun removeTracksFromQueue(indices: Collection<Int>) {
        val snapshot = _state.value
        val currentIndex = snapshot.queueCurrentIndex
        val targets = indices.filterTo(sortedSetOf<Int>()) {
            it in snapshot.queue.indices && it != currentIndex
        }
        if (targets.isEmpty()) return
        if (snapshot.jam.isActive) {
            targets.forEach { index ->
                snapshot.queue.getOrNull(index)?.let { routeJamAction(JamAction.RemoveTrack(it.id)) }
            }
            return
        }
        val updated = queueEngine.removeIndices(targets)
        if (updated.tracks.isEmpty()) closePlayer() else refreshQueuePrefetch()
        refreshSmartOrbit()
    }

    private fun removeFromQueueLocal(index: Int) {
        val snapshot = queueEngine.remove(index)
        if (snapshot.tracks.isEmpty()) {
            closePlayer()
        } else {
            refreshQueuePrefetch()
        }
        refreshSmartOrbit()
    }

    fun undoQueueRemoval() {
        if (jamController.rejectGuestLocalMutation()) return
        queueEngine.undoRemove()
        refreshQueuePrefetch()
    }

    fun moveQueueItem(from: Int, to: Int) {
        if (jamController.rejectGuestLocalMutation()) return
        queueEngine.move(from, to)
        refreshQueuePrefetch()
    }

    fun toggleEndlessListening() {
        if (_state.value.currentTrack?.isLiveRadio() == true) return
        val enabled = !queueEngine.state.value.radioEnabled
        preferences.setEndlessListeningEnabled(enabled)
        queueEngine.setRadioEnabled(enabled)
        // Generated radio picks are never part of a saved user queue. Clear an old buffer before
        // either starting a fresh listening session or turning the feature off; the engine keeps
        // the selected track and its playback position intact.
        queueEngine.clearAutomaticTracks()
        radioJob?.cancel()
        if (enabled) {
            beginRadioSession()
            ensureRadioTail(force = true)
        } else {
            radioSession.set(null)
        }
    }

    /** Called when the Endless Listening list reaches its tail: append a fresh 12-song page. */
    fun loadMoreEndlessRecommendations() {
        if (jamController.rejectGuestLocalMutation()) return
        val snapshot = queueEngine.state.value
        if (!snapshot.radioEnabled || snapshot.currentTrack?.isLiveRadio() == true) return
        val visibleUpcoming = queueEngine.upcoming(ENDLESS_SCROLL_LOOKAHEAD).size
        ensureRadioTail(
            force = true,
            targetUpcomingOverride = (visibleUpcoming + ENDLESS_SCROLL_APPEND_BATCH)
                .coerceAtLeast(radioTailTargetUpcoming(_state.value.audioSettings.advancedQueuePrefetchTracks)),
            minimumAdditions = ENDLESS_SCROLL_APPEND_BATCH
        )
    }

    fun startSongRadio() {
        if (_state.value.currentTrack?.isLiveRadio() == true) return
        if (jamController.rejectGuestLocalMutation()) return
        preferences.setEndlessListeningEnabled(true)
        if (!queueEngine.state.value.radioEnabled) queueEngine.setRadioEnabled(true)
        // Song radio replaces its ephemeral recommendation buffer instead of accumulating an
        // invisible random tail inside the active persistent queue.
        queueEngine.clearAutomaticTracks()
        radioJob?.cancel()
        beginRadioSession()
        ensureRadioTail(force = true, insertAfterCurrent = true)
    }

    private fun beginRadioSession() {
        val snapshot = queueEngine.state.value
        val seed = snapshot.currentTrack?.takeUnless { it.isLiveRadio() || isLocalPlaybackTrack(it) }
        radioSession.set(seed?.let { RadioSession(spaceId = snapshot.spaceId, seed = it) })
    }

    fun startSongRadioFrom(track: Track) {
        playFrom(listOf(track), track)
        startSongRadio()
    }

    fun playSimilarSong(track: Track) {
        val jam = _state.value.jam
        if (jam.role != JamRole.Guest) {
            queueEngine.playNext(track)
            playQueueTrack(track)
            return
        }
        val existingIndex = jam.session?.queue?.indexOfFirst { it.id == track.id } ?: -1
        when (jamSimilarSongAction(jam, existingIndex)) {
            JamSimilarSongAction.SelectExisting -> routeJamAction(JamAction.SelectIndex(existingIndex))
            JamSimilarSongAction.AddOnly -> routeJamAction(JamAction.AddTrack(toJamTrack(track)))
            JamSimilarSongAction.Reject -> jamController.rejectGuestLocalMutation()
            JamSimilarSongAction.AddThenSelect -> addAndSelectJamTrack(track)
        }
    }

    private fun addAndSelectJamTrack(track: Track) {
        jamSimilarSongJob?.cancel()
        jamSimilarSongJob = viewModelScope.launch {
            if (!routeJamAction(JamAction.AddTrack(toJamTrack(track)))) return@launch
            val index = withTimeoutOrNull(JAM_SIMILAR_SONG_SELECT_TIMEOUT_MS) {
                jamController.state
                    .map { jam -> jam.session?.queue?.indexOfFirst { it.id == track.id } ?: -1 }
                    .first { it >= 0 }
            } ?: return@launch
            routeJamAction(JamAction.SelectIndex(index))
        }
    }

    private fun observeSimilarSongsSeed() {
        similarSongsSeedJob?.cancel()
        similarSongsSeedJob = viewModelScope.launch {
            val seedTrack = _state.map { it.currentTrack }.distinctUntilChanged()
            val playerVisible = _state.map { it.selectedTab == DerbisTab.Player }.distinctUntilChanged()
            combine(seedTrack, playerVisible, ::Pair).collect { (track, visible) ->
                refreshSimilarSongs(track, visible)
            }
        }
    }

    private fun refreshSimilarSongs(track: Track?, playerVisible: Boolean) {
        if (track == null || !playerVisible) {
            if (similarSongsJob?.isActive == true) {
                similarSongsJob?.cancel()
                similarSongsSeedIdentity = ""
            }
            similarSongsJob = null
            if (track == null) {
                similarSongsSeedIdentity = ""
                if (_state.value.similarSongs.isNotEmpty() || _state.value.similarSongsLoading) {
                    _state.update { it.copy(similarSongs = emptyList(), similarSongsLoading = false) }
                }
            }
            return
        }

        val seedIdentity = playbackIdentity(track)
        if (seedIdentity == similarSongsSeedIdentity) return
        similarSongsJob?.cancel()
        similarSongsSeedIdentity = seedIdentity
        val generation = similarSongsGeneration.incrementAndGet()
        _state.update { it.copy(similarSongs = emptyList(), similarSongsLoading = true) }
        similarSongsJob = viewModelScope.launch {
            try {
                delay(SIMILAR_SONGS_DEBOUNCE_MS)
                val pool = try {
                    repository.radio(track, _state.value.languageCode, SimilarSongsSelector.POOL_SIZE)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptyList()
                }
                if (generation != similarSongsGeneration.get()) return@launch
                rememberRelatedCandidates(track, pool)
                val exclusions = _state.value.artistExclusions
                val queuedTracks = queueEngine.state.value.tracks
                val bonusScores = smartOrbitPool.bonusScores
                val rankingProfile = smartRankingProfile(bonusScores)
                val selected = withContext(Dispatchers.Default) {
                    val allowed = exclusions.filterTracks(pool)
                    val ordered = rankingProfile?.let { profile ->
                        ListeningSignalRanker.rank(
                            candidates = allowed,
                            profile = profile,
                            limit = allowed.size,
                            contextArtist = track.artist,
                            bonusScores = bonusScores
                        )
                    } ?: allowed
                    SimilarSongsSelector.select(
                        candidates = ordered,
                        seed = track,
                        excludedIdentities = queuedTracks.mapTo(HashSet(), ::playbackIdentity)
                    )
                }
                if (generation != similarSongsGeneration.get()) return@launch
                if (selected.isEmpty()) similarSongsSeedIdentity = ""
                _state.update { it.copy(similarSongs = selected, similarSongsLoading = false) }
            } finally {
                if (generation == similarSongsGeneration.get() && _state.value.similarSongsLoading) {
                    _state.update { it.copy(similarSongsLoading = false) }
                }
            }
        }
    }

    fun setLyricsTranslationEnabled(value: Boolean) {
        preferences.setLyricsTranslationEnabled(value)
        _state.update {
            it.copy(
                lyricsTranslationEnabled = value,
                lyricsTranslationState = LyricsTranslationState.DISABLED
            )
        }
        _state.value.currentTrack?.let { track ->
            fetchLyrics(track)
            prefetchLyricsAround(track)
        }
    }

    fun setLyricsProviderOrdering(ordering: LyricsProviderOrdering) {
        val stable = LyricsProviderOrdering.decode(ordering.encode())
        _state.update { it.copy(lyricsProviderOrdering = stable) }
        viewModelScope.launch {
            preferences.setLyricsProviderOrdering(stable)
            _state.value.currentTrack?.let { track ->
                fetchLyrics(track)
                prefetchLyricsAround(track)
            }
        }
    }

    fun adjustLyricsLatencyOffset(routeKey: String?, bluetooth: Boolean, deltaMs: Long) {
        updateLyricsLatencyProfiles { profiles ->
            profiles.withLatencyOffset(routeKey, bluetooth, profiles.resolve(routeKey, bluetooth) + deltaMs)
        }
    }

    fun clearLyricsLatencyOffset(routeKey: String) {
        updateLyricsLatencyProfiles { profiles -> profiles.withoutDevice(routeKey) }
    }

    fun adjustLyricsTrackOffset(trackId: String, deltaMs: Long) {
        updateLyricsLatencyProfiles { profiles ->
            profiles.withTrackOffset(trackId, profiles.trackOffsetMs(trackId) + deltaMs)
        }
    }

    fun setLyricsTrackOffset(trackId: String, offsetMs: Long) {
        updateLyricsLatencyProfiles { profiles -> profiles.withTrackOffset(trackId, offsetMs) }
    }

    private fun updateLyricsLatencyProfiles(transform: (LyricsLatencyProfiles) -> LyricsLatencyProfiles) {
        var updatedProfile: LyricsLatencyProfiles? = null
        _state.update { current ->
            val updated = transform(current.lyricsLatencyProfiles)
            updatedProfile = updated.takeIf { it != current.lyricsLatencyProfiles }
            current.copy(lyricsLatencyProfiles = updated)
        }
        updatedProfile?.let { profile ->
            viewModelScope.launch { preferences.setLyricsLatencyProfiles(profile) }
        }
    }

    fun selectChart(regionId: String) {
        val normalizedRegionId = ChartsCatalog.supportedRegion(regionId)?.id ?: return
        if (preferences.chartRegionId() != normalizedRegionId) preferences.setChartRegionId(normalizedRegionId)
        val current = _state.value
        if (
            !ChartsCatalog.requiresReload(
                requestedId = normalizedRegionId,
                currentId = current.selectedChartId,
                hasCharts = current.charts.isNotEmpty(),
                isLoading = current.isLoadingCharts
            )
        ) return
        val languageCode = current.languageCode
        val cached = chartsByRegion[chartsCacheKey(languageCode, normalizedRegionId)].orEmpty()
        _state.update {
            it.copy(
                selectedChartId = normalizedRegionId,
                charts = cached,
                isLoadingCharts = cached.isEmpty()
            )
        }
        loadCharts(normalizedRegionId)
        prefetchChartRegions(normalizedRegionId)
        if (cached.isNotEmpty()) upgradeSelectedChartArtwork(normalizedRegionId)
    }

    private fun upgradeSelectedChartArtwork(regionId: String) {
        val languageCode = _state.value.languageCode
        val charts = _state.value.charts.takeIf { _state.value.selectedChartId == regionId }.orEmpty()
        if (charts.none(::isChartArtworkPlaceholder)) return
        chartArtworkJob?.cancel()
        chartArtworkJob = viewModelScope.launch(Dispatchers.IO) {
            val country = ChartsCatalog.region(regionId).country
            var latest: List<Track>? = null
            for (batch in charts.filter(::isChartArtworkPlaceholder).chunked(CHART_ARTWORK_BATCH_SIZE)) {
                val replacements = chartsRepository.officialChartArtwork(batch, country)
                    .filterNot(::isChartArtworkPlaceholder)
                    .associateBy { it.id }
                if (!isActive) return@launch
                if (replacements.isEmpty()) continue
                _state.update { current ->
                    if (current.selectedChartId != regionId || current.languageCode != languageCode) return@update current
                    val next = current.charts.map { track ->
                        if (isChartArtworkPlaceholder(track)) replacements[track.id] ?: track else track
                    }
                    if (next == current.charts) current else current.copy(charts = next).also { latest = next }
                }
            }
            val updated = latest ?: return@launch
            val current = _state.value
            if (current.charts !== updated || current.selectedChartId != regionId || current.languageCode != languageCode) return@launch
            chartsByRegion[chartsCacheKey(languageCode, regionId)] = updated
            preferences.saveChartTracks(updated, languageCode, regionId)
        }
    }

    private fun warmChartRegionMemoryCache() {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        chartMemoryWarmJob?.cancel()
        chartCatalogPrimeJob?.cancel()
        chartMemoryWarmJob = viewModelScope.launch(Dispatchers.IO) {
            val languageCode = _state.value.languageCode
            val regionIds = ChartsCatalog.regions.map { it.id }
            val stored = preferences.loadChartTracksByRegion(languageCode, regionIds)
            stored.forEach { (regionId, tracks) ->
                val repaired = DerbisStartupCatalog.repairTracks(tracks, languageCode)
                if (repaired.isNotEmpty()) chartsByRegion[chartsCacheKey(languageCode, regionId)] = repaired
            }

            val editorial = runCatching { chartsRepository.cachedCountryCharts(50) }.getOrDefault(emptyMap())
            editorial.forEach { (regionId, tracks) ->
                if (tracks.isNotEmpty()) {
                    chartsByRegion.putIfAbsent(chartsCacheKey(languageCode, regionId), tracks)
                }
            }
            if (!isActive || _state.value.languageCode != languageCode) return@launch

            val selectedId = _state.value.selectedChartId
            val selected = chartsByRegion[chartsCacheKey(languageCode, selectedId)].orEmpty()
            if (selected.isNotEmpty()) publishPrefetchedCharts(languageCode, selectedId, selected)
            primeAllChartRegions(languageCode)
        }
    }

    private fun primeAllChartRegions(languageCode: String) {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        chartCatalogPrimeJob?.cancel()
        val appContext = getApplication<Application>().applicationContext
        val concurrency = if (adaptivePlaybackPolicy.current(videoMode = false).lowRam) 1 else 2
        chartCatalogPrimeJob = viewModelScope.launch(Dispatchers.IO) {
            val semaphore = Semaphore(concurrency)
            ChartsCatalog.regions.take(CHART_PRIME_REGION_COUNT).map { region ->
                async {
                    semaphore.withPermit {
                        if (!isActive || _state.value.languageCode != languageCode) return@withPermit
                        val cacheKey = chartsCacheKey(languageCode, region.id)
                        if (isChartCacheFresh(cacheKey) || chartsByRegion[cacheKey].orEmpty().isNotEmpty()) return@withPermit
                        val result = runCatching { chartsRepository.topSongs(region.country) }.getOrDefault(emptyList())
                        if (result.isEmpty() || !isActive || _state.value.languageCode != languageCode) return@withPermit
                        chartsByRegion[cacheKey] = result
                        chartsFreshAt[cacheKey] = System.currentTimeMillis()
                        preferences.saveChartTracks(result, languageCode, region.id)
                        DerbisArtworkCache.preloadHome(appContext, result, 8)
                        publishPrefetchedCharts(languageCode, region.id, result)
                    }
                }
            }.awaitAll()
        }
    }

    private fun prefetchChartRegions(anchorRegionId: String) {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        val languageCode = _state.value.languageCode
        val regions = ChartsCatalog.regions
        val anchorIndex = regions.indexOfFirst { it.id == anchorRegionId }.coerceAtLeast(0)
        val candidateIds = buildList {
            addAll(regions.drop(anchorIndex + 1).take(4).map { it.id })
            addAll(regions.take(anchorIndex).takeLast(2).map { it.id })
            addAll(listOf("it", "us", "gb", "es", "fr", "de"))
        }
            .asSequence()
            .distinct()
            .filter { it != anchorRegionId }
            .take(8)
            .toList()
        if (candidateIds.isEmpty()) return
        chartPrefetchJob?.cancel()
        val appContext = getApplication<Application>().applicationContext
        chartPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            val semaphore = Semaphore(3)
            candidateIds.map { regionId ->
                async {
                    semaphore.withPermit {
                        if (!isActive || _state.value.languageCode != languageCode) return@withPermit
                        val cacheKey = chartsCacheKey(languageCode, regionId)
                        if (chartsByRegion[cacheKey].orEmpty().isNotEmpty()) return@withPermit
                        val stored = preferences.loadChartTracks(languageCode, regionId)
                        if (stored.isNotEmpty()) {
                            chartsByRegion[cacheKey] = stored
                            DerbisArtworkCache.preloadHome(appContext, stored, 8)
                            publishPrefetchedCharts(languageCode, regionId, stored)
                            return@withPermit
                        }
                        val region = ChartsCatalog.region(regionId)
                        val result = runCatching { chartsRepository.topSongs(region.country) }.getOrDefault(emptyList())
                        if (result.isEmpty() || !isActive || _state.value.languageCode != languageCode) return@withPermit
                        chartsByRegion[cacheKey] = result
                        chartsFreshAt[cacheKey] = System.currentTimeMillis()
                        preferences.saveChartTracks(result, languageCode, regionId)
                        DerbisArtworkCache.preloadHome(appContext, result, 8)
                        publishPrefetchedCharts(languageCode, regionId, result)
                    }
                }
            }.awaitAll()
        }
    }

    private fun publishPrefetchedCharts(languageCode: String, regionId: String, charts: List<Track>) {
        if (_state.value.languageCode != languageCode || _state.value.selectedChartId != regionId) return
        _state.update { current ->
            if (current.languageCode != languageCode || current.selectedChartId != regionId) current
            else current.copy(charts = charts, isLoadingCharts = false)
        }
        if (_state.value.selectedChartId == regionId) upgradeSelectedChartArtwork(regionId)
    }

    private fun loadCharts(regionId: String = _state.value.selectedChartId, deferUntilHomeIdle: Boolean = false) {
        val requestGeneration = chartsRequestGeneration.incrementAndGet()
        chartsJob?.cancel()
        chartsJob = viewModelScope.launch {
            val initialState = _state.value
            val languageCode = initialState.languageCode
            val cacheKey = chartsCacheKey(languageCode, regionId)
            val hasVisibleCharts = initialState.charts.isNotEmpty()
            val hasRegionData = chartsByRegion.containsKey(cacheKey)
            if (!isActive || _state.value.languageCode != languageCode || _state.value.selectedChartId != regionId) return@launch
            _state.update { current ->
                if (current.selectedChartId != regionId) current
                else current.copy(
                    isLoadingCharts = HomeOfflinePolicy.remoteLoading(
                        current.isLoadingCharts || !hasVisibleCharts,
                        current.isDeviceOffline
                    )
                )
            }

            if (isChartCacheFresh(cacheKey)) {
                val cached = chartsByRegion[cacheKey].orEmpty()
                _state.update { current ->
                    if (current.selectedChartId != regionId || cached.isEmpty()) current
                    else current.copy(charts = cached, isLoadingCharts = false)
                }
                upgradeSelectedChartArtwork(regionId)
                return@launch
            }

            if (!hasRegionData) {
                val stored = withContext(Dispatchers.IO) { preferences.loadChartTracks(languageCode, regionId) }
                if (stored.isNotEmpty()) {
                    chartsByRegion[chartsCacheKey(languageCode, regionId)] = stored
                    if (
                        isActive &&
                        chartsRequestGeneration.get() == requestGeneration &&
                        _state.value.languageCode == languageCode &&
                        _state.value.selectedChartId == regionId
                    ) {
                        _state.update { current ->
                            if (current.selectedChartId != regionId) current
                            else current.copy(charts = stored, isLoadingCharts = false)
                        }
                        upgradeSelectedChartArtwork(regionId)
                    }
                }
            }

            if (!HomeOfflinePolicy.shouldAttemptRemoteRefresh(_state.value.isDeviceOffline)) {
                _state.update { current ->
                    if (current.isLoadingCharts) current.copy(isLoadingCharts = false) else current
                }
                return@launch
            }

            val region = ChartsCatalog.region(regionId)
            val result = try {
                chartsRepository.topSongs(region.country)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.w(error, "Charts refresh failed for %s", regionId)
                emptyList()
            }
            if (
                !isActive ||
                chartsRequestGeneration.get() != requestGeneration ||
                _state.value.languageCode != languageCode ||
                _state.value.selectedChartId != regionId
            ) return@launch

            if (result.isEmpty()) {
                _state.update { current ->
                    if (current.selectedChartId == regionId) current.copy(isLoadingCharts = false) else current
                }
                return@launch
            }

            chartArtworkJob?.cancel()
            chartsByRegion[cacheKey] = result
            chartsFreshAt[cacheKey] = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                preferences.saveChartTracks(result, languageCode, regionId)
            }
            if (deferUntilHomeIdle && _state.value.charts != result) awaitHomeUiIdle()
            if (
                !isActive ||
                chartsRequestGeneration.get() != requestGeneration ||
                _state.value.languageCode != languageCode ||
                _state.value.selectedChartId != regionId
            ) return@launch

            _state.update { current ->
                if (current.selectedChartId != regionId) current
                else if (current.charts == result && !current.isLoadingCharts) current
                else current.copy(charts = result, isLoadingCharts = false)
            }
            upgradeSelectedChartArtwork(regionId)
            persistHomeSnapshot()
            refreshHomeResonanceIfStale()
            val startupPlan = homeStartupWorkPlan()
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
                viewModelScope.launch(Dispatchers.IO) {
                    if (deferUntilHomeIdle) awaitHomeUiIdle(startupPlan)
                    if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return@launch
                    DerbisArtworkCache.preloadHome(
                        getApplication<Application>().applicationContext,
                        result,
                        startupPlan.chartArtworkCount
                    )
                }
                enrichCharts(regionId, result, deferUntilHomeIdle)
                refreshOfficialMetadataBatch(result, 6, deferUntilHomeIdle)
            }
        }
    }

    private fun enrichCharts(regionId: String, charts: List<Track>, deferUntilHomeIdle: Boolean = false) {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        chartEnrichJob?.cancel()
        chartEnrichJob = viewModelScope.launch(Dispatchers.IO) {
            val startupPlan = homeStartupWorkPlan()
            val enrichmentCount = if (deferUntilHomeIdle) startupPlan.chartEnrichmentCount else 6
            val hot = charts.take(enrichmentCount)
            val semaphore = Semaphore(if (deferUntilHomeIdle) startupPlan.chartEnrichmentConcurrency else 2)
            val replacements = coroutineScope {
                hot.mapIndexed { index, entry ->
                    async {
                        semaphore.withPermit {
                            enrichChartEntry(
                                regionId = regionId,
                                entry = entry,
                                warm = index < if (deferUntilHomeIdle) startupPlan.chartWarmCount else 2,
                                deferUntilHomeIdle = deferUntilHomeIdle
                            )
                        }
                    }
                }.awaitAll().filterNotNull().toMap()
            }
            if (replacements.isEmpty() || !isActive || _state.value.selectedChartId != regionId) return@launch
            if (deferUntilHomeIdle) awaitHomeUiIdle()
            _state.update { current ->
                if (current.selectedChartId != regionId) return@update current
                val updatedCharts = current.charts.map { chart -> replacements[chart.id] ?: chart }
                if (updatedCharts == current.charts) current else current.copy(charts = updatedCharts)
            }
            persistHomeSnapshot()
        }
    }

    private suspend fun enrichChartEntry(
        regionId: String,
        entry: Track,
        warm: Boolean,
        deferUntilHomeIdle: Boolean = false
    ): Pair<String, Track>? {
        if (!currentCoroutineContext().isActive || _state.value.selectedChartId != regionId) return null
        if (deferUntilHomeIdle) awaitHomeUiIdle()
        val match = if (entry.videoUrl.isNotBlank()) {
            entry
        } else {
            runCatchingPreservingCancellation {
                repository.searchSongMatch(entry.title, entry.artist, _state.value.languageCode)
            }.getOrNull() ?: return null
        }
        if (!currentCoroutineContext().isActive || _state.value.selectedChartId != regionId) return null
        val enriched = DerbisPersonalOrbit.preferAlbumArtwork(entry, match).copy(
            id = match.id,
            videoUrl = match.videoUrl,
            durationMs = if (match.durationMs > 0L) match.durationMs else entry.durationMs
        )
        if (warm) {
            if (deferUntilHomeIdle) awaitHomeUiIdle()
            val resolved = resolver.prefetch(match)
            if (resolved != null) runCatching { playbackWarmup.prime(resolved) }
        }
        return entry.id to enriched
    }

    fun removeRecentSearch(track: Track) {
        val identity = DerbisPersonalOrbit.identityKey(track)
        val matches: (Track) -> Boolean = { candidate ->
            candidate.id == track.id || DerbisPersonalOrbit.identityKey(candidate) == identity
        }
        var changed = false
        val applied = _state.updateAndGet { state ->
            val updated = state.recentSearches.filterNot(matches)
            val updatedOrbit = state.personalOrbitTracks.filterNot(matches)
            changed = updated.size != state.recentSearches.size ||
                updatedOrbit.size != state.personalOrbitTracks.size
            if (!changed) {
                state
            } else {
                state.copy(recentSearches = updated, personalOrbitTracks = updatedOrbit)
            }
        }
        if (!changed) return
        val persistedSearches = applied.recentSearches
        val persistedOrbit = applied.personalOrbitTracks
        val languageCode = applied.languageCode
        viewModelScope.launch(Dispatchers.IO) {
            preferences.saveRecentSearches(persistedSearches)
            preferences.savePersonalOrbitTracks(persistedOrbit, languageCode)
        }
    }

    fun toggleFavorite(track: Track) {
        if (track.isLiveRadio()) return
        viewModelScope.launch {
            val (updated, isFavorite) = favoriteMutationMutex.withLock {
                val updated = favoritesStore.toggleFavorite(track)
                val timestamps = favoritesStore.loadTimestampsSuspending()
                val isFavorite = areAllFavoriteTracks(updated, listOf(track))
                _state.update { state ->
                    state.copy(
                        favorites = updated,
                        favoriteIds = updated.map { favorite -> favorite.id }.toSet(),
                        favoriteTimestamps = timestamps
                    )
                }
                updated to isFavorite
            }
            refreshForgottenFavorites()
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
                DerbisArtworkCache.preloadPriority(
                    getApplication<Application>().applicationContext,
                    updated,
                    6
                )
            }
            recordSmartFavorite(track, isFavorite)
            autoDownloadFavorite(track, isFavorite)
        }
    }

    private fun autoDownloadFavorite(track: Track, becameFavorite: Boolean) {
        if (!dataSaverAllowsAutomaticDownload()) return
        val current = _state.value
        val eligible = com.yasuda.derbis.player.PlaybackAutomationPolicy.shouldAutoDownloadFavorite(
            enabled = current.automationSettings.autoDownloadFavorites,
            becameFavorite = becameFavorite,
            trackId = track.id,
            downloadedTrackIds = current.downloadedTrackIds,
            downloadingKeys = current.downloadingTrackIds,
            downloadKey = downloadKeyFor(track)
        )
        if (!eligible) return
        exportTrack(track)
    }

    fun setAutomationSettings(value: DerbisAutomationSettings) {
        val normalized = value.normalized()
        if (normalized == _state.value.automationSettings) return
        _state.update { it.copy(automationSettings = normalized) }
        viewModelScope.launch(Dispatchers.IO) {
            applyAutomationSettings(normalized, persist = true)
        }
    }

    private suspend fun applyAutomationSettings(
        requested: DerbisAutomationSettings,
        persist: Boolean
    ) {
        automationMutationMutex.withLock {
            val latest = _state.value.automationSettings
            if (persist && latest != requested) return
            val effective = if (persist) requested else latest
            if (persist) preferences.setAutomationSettings(effective)
            com.yasuda.derbis.player.BedtimeSleepScheduler.apply(
                getApplication<Application>().applicationContext,
                effective
            )
        }
    }

    fun toggleCurrentAlbumFavorite() {
        val tracks = _state.value.albumDetail?.tracks.orEmpty()
        if (tracks.isEmpty() || albumFavoriteJob?.isActive == true) return
        albumFavoriteJob = viewModelScope.launch {
            val updated = favoriteMutationMutex.withLock {
                favoritesStore.toggleFavorites(tracks).also { favorites ->
                    val timestamps = favoritesStore.loadTimestampsSuspending()
                    _state.update { state ->
                        state.copy(
                            favorites = favorites,
                            favoriteIds = favorites.map { favorite -> favorite.id }.toSet(),
                            favoriteTimestamps = timestamps
                        )
                    }
                }
            }
            refreshForgottenFavorites()
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
                DerbisArtworkCache.preloadPriority(
                    getApplication<Application>().applicationContext,
                    updated,
                    6
                )
            }
        }
    }

    fun toggleFavorites(tracks: List<Track>) {
        val cleanTracks = tracks
            .asSequence()
            .filterNot { track -> track.isLiveRadio() }
            .distinctBy { track ->
                track.id.ifBlank {
                    track.isrc.ifBlank {
                        track.audioVideoId.ifBlank { track.title + "|" + track.artist }
                    }
                }
            }
            .toList()
        if (cleanTracks.isEmpty()) return
        viewModelScope.launch {
            val updated = favoriteMutationMutex.withLock {
                favoritesStore.toggleFavorites(cleanTracks).also { favorites ->
                    val timestamps = favoritesStore.loadTimestampsSuspending()
                    _state.update { state ->
                        state.copy(
                            favorites = favorites,
                            favoriteIds = favorites.map { favorite -> favorite.id }.toSet(),
                            favoriteTimestamps = timestamps
                        )
                    }
                }
            }
            refreshForgottenFavorites()
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
                DerbisArtworkCache.preloadPriority(
                    getApplication<Application>().applicationContext,
                    updated,
                    6
                )
            }
            cleanTracks.forEach { track ->
                val isFavorite = areAllFavoriteTracks(updated, listOf(track))
                recordSmartFavorite(track, isFavorite)
                autoDownloadFavorite(track, isFavorite)
            }
        }
    }

    fun removeFavorites(tracks: List<Track>) {
        val ids = tracks.map { it.id }.filter(String::isNotBlank).toSet()
        if (ids.isEmpty()) return
        val current = _state.value.favorites
        val updated = current.filterNot { it.id in ids }
        if (updated.size == current.size) return
        _state.update {
            it.copy(
                favorites = updated,
                favoriteIds = updated.map { favorite -> favorite.id }.toSet(),
                favoriteTimestamps = it.favoriteTimestamps - ids
            )
        }
        viewModelScope.launch(Dispatchers.IO) { favoritesStore.saveSuspending(updated) }
        refreshForgottenFavorites()
        _state.update { it.copy(offlineExportMessage = "Rimossi dai preferiti: ${current.size - updated.size}") }
    }

    fun exportCurrentTrack() {
        val track = _state.value.currentTrack ?: return
        exportTrack(track)
    }

    fun openArtist(track: Track) {
        val reference = artistReferenceOf(track) ?: return
        openArtistReference(name = reference.name, browseId = reference.browseId)
    }

    suspend fun trackCredits(track: Track, retry: Boolean = false): TrackCredits =
        trackCreditsRepository.load(track, retry)

    suspend fun playerArtistHits(track: Track, resolveArtwork: Boolean): List<ArtistHit> {
        if (track.isLiveRadio()) return emptyList()
        val (credits, displayCandidates) = withContext(Dispatchers.Default) {
            val structured = artistCredits(track.artist, track.artistBrowseIds)
            structured to if (structured.size >= 2) emptyList() else artistDisplayCandidates(track.artist)
        }

        if (credits.size >= 2) {
            val fallbacks = credits.map { credit ->
                ArtistHit(
                    name = credit.name,
                    subscribers = "",
                    thumbnailUrl = "",
                    accentStart = track.accentStart,
                    accentEnd = track.accentEnd,
                    browseId = credit.browseId
                )
            }
            if (!resolveArtwork) return fallbacks

            return coroutineScope {
                fallbacks.map { fallback ->
                    async {
                        if (!isNavigableArtistName(fallback.name)) {
                            fallback
                        } else {
                            val resolved = runCatchingPreservingCancellation {
                                if (fallback.browseId.isNotBlank()) {
                                    artistRepository.artistHit(fallback.browseId, fallback.name)
                                } else {
                                    artistRepository.artistHitFor(fallback.name)
                                }
                            }.getOrNull()
                            resolved?.copy(
                                name = fallback.name,
                                browseId = fallback.browseId.ifBlank { resolved.browseId }
                            ) ?: fallback
                        }
                    }
                }.awaitAll()
            }
        }

        if (!resolveArtwork || displayCandidates.size < 2) return emptyList()

        val exactCombinedArtist = runCatchingPreservingCancellation {
            artistRepository.artistHitFor(track.artist)
        }.getOrNull()
        if (exactCombinedArtist != null && artistIdentityMatches(exactCombinedArtist.name, track.artist)) {
            return emptyList()
        }

        val resolved = coroutineScope {
            displayCandidates.map { name ->
                async {
                    runCatchingPreservingCancellation {
                        artistRepository.artistHitFor(name)
                    }.getOrNull()
                        ?.takeIf { hit -> artistIdentityMatches(hit.name, name) }
                        ?.copy(name = name)
                }
            }.awaitAll()
        }
        if (resolved.any { it == null }) return emptyList()

        val hits = resolved.filterNotNull()
            .distinctBy { hit -> hit.browseId.ifBlank { artistIdentityKey(hit.name) } }
        return hits.takeIf { it.size == displayCandidates.size } ?: emptyList()
    }

    fun openArtistFromPlayer(track: Track) {
        val reference = artistReferenceOf(track) ?: return
        restorePlayerReturnDetail()
        openArtistReference(name = reference.name, browseId = reference.browseId)
        if (_state.value.selectedTab == DerbisTab.Player) {
            moveToTab(previousTab(DerbisTab.Player), rememberCurrent = false)
        }
    }

    fun openArtistFromPlayer(hit: ArtistHit) {
        restorePlayerReturnDetail()
        openArtistReference(
            name = hit.name,
            browseId = hit.browseId,
            artworkHint = hit.thumbnailUrl
        )
        if (_state.value.selectedTab == DerbisTab.Player) {
            moveToTab(previousTab(DerbisTab.Player), rememberCurrent = false)
        }
    }

    fun openArtistFromAlbum() {
        val album = _state.value.albumDetail?.album ?: return
        openArtistReference(name = album.artist, browseId = album.artistBrowseId)
    }

    fun openArtistRelease(release: ArtistRelease, artistName: String) {
        openAlbumInternal(
            album = AlbumHit(
                title = release.title,
                artist = artistName.ifBlank { release.subtitle },
                year = release.year,
                thumbnailUrl = release.thumbnailUrl,
                query = listOf(release.title, artistName.ifBlank { release.subtitle }, "album").filter { it.isNotBlank() }.joinToString(" "),
                browseId = release.browseId
            ),
            returnTarget = DetailReturnTarget.Artist
        )
    }

    /**
     * Resolves the track list for [release] without disturbing the global album-detail UI state.
     * Used by the Liquid Glass artist page for its per-selection tracklist. Empty list on failure.
     */
    suspend fun loadArtistReleaseTracks(release: ArtistRelease, artistName: String): List<Track> {
        val album = AlbumHit(
            title = release.title,
            artist = artistName.ifBlank { release.subtitle },
            year = release.year,
            thumbnailUrl = release.thumbnailUrl,
            query = listOf(release.title, artistName.ifBlank { release.subtitle }, "album")
                .filter(String::isNotBlank)
                .joinToString(" "),
            browseId = release.browseId
        )
        val languageCode = _state.value.languageCode
        val providerDetail = runCatching { repository.albumDetail(album, languageCode) }.getOrNull()
        val detail = if (providerDetail?.tracks.isNullOrEmpty()) {
            appleCatalogAlbumDetail(album, languageCode) ?: providerDetail
        } else {
            providerDetail
        }
        return detail?.tracks.orEmpty()
    }

    /** Queues a batch download for every track of [release]. */
    fun exportArtistRelease(release: ArtistRelease, artistName: String) {
        exportAlbumHit(
            AlbumHit(
                title = release.title,
                artist = artistName.ifBlank { release.subtitle },
                year = release.year,
                thumbnailUrl = release.thumbnailUrl,
                query = listOf(release.title, artistName.ifBlank { release.subtitle }, "album")
                    .filter(String::isNotBlank)
                    .joinToString(" "),
                browseId = release.browseId
            )
        )
    }

    fun openArtistByName(name: String) {
        openArtistReference(name = name, browseId = "")
    }

    private fun openArtistReference(name: String, browseId: String, artworkHint: String = "") {
        playerReturnDetail = null
        val clean = name.trim()
        val normalizedBrowseId = browseId.trim()
        if (!isNavigableArtistName(clean)) return
        val requestedArtistListStateKey = nextArtistListStateKey(normalizedBrowseId)
        artistJob?.cancel()
        artistLoreJob?.cancel()
        artistMotionJob?.cancel()
        val previous = _state.value
        val previousProfileMatches = previous.artistProfile?.let { profile ->
            if (normalizedBrowseId.isNotBlank()) {
                profile.browseId.equals(normalizedBrowseId, ignoreCase = true)
            } else {
                profile.name.equals(clean, ignoreCase = true)
            }
        } == true
        val previousAlbum = previous.albumDetail
        val previousProfile = previous.artistProfile
        if (previous.showAlbum && previousAlbum != null) {
            pushDetailPage(DetailPage.AlbumPage(previousAlbum))
        } else if (previous.showArtist && previousProfile != null && !previousProfileMatches) {
            pushDetailPage(
                DetailPage.ArtistPage(
                    profile = previousProfile,
                    listStateKey = previous.artistListStateKey.ifBlank {
                        nextArtistListStateKey(previousProfile.browseId)
                    }
                )
            )
        }
        val placeholder = artistPlaceholder(normalizedBrowseId, clean, artworkHint)
        artistPlaceholder = placeholder
        _state.update { current ->
            val sameProfile = current.artistProfile?.let { profile ->
                if (normalizedBrowseId.isNotBlank()) {
                    profile.browseId.equals(normalizedBrowseId, ignoreCase = true)
                } else {
                    profile.name.equals(clean, ignoreCase = true)
                }
            } == true
            current.copy(
                showAlbum = false,
                showArtist = true,
                artistLoading = true,
                artistError = null,
                artistProfile = current.artistProfile?.takeIf { sameProfile && it.hasBio } ?: placeholder,
                artistMotionArtwork = current.artistMotionArtwork.takeIf { sameProfile },
                artistListStateKey = requestedArtistListStateKey,
                artistRequestName = clean,
                openPlaylist = null,
                detailReturnTarget = DetailReturnTarget.None
            )
        }
        placeholder?.let(::refreshArtistMotionArtwork)
        artistJob = viewModelScope.launch {
            coroutineScope {
                val biographyDeferred = async {
                    runCatchingPreservingCancellation { artistRepository.biographyFor(clean, normalizedBrowseId) }.getOrNull()
                }
                val profileDeferred = async {
                    resolveArtistProfileReference(
                        browseId = normalizedBrowseId,
                        name = clean,
                        isActive = { isActive },
                        profileByBrowseId = { id, fallbackName ->
                            artistRepository.profile(id, fallbackName) { preview ->
                                publishArtistPreview(preview, requestedArtistListStateKey, biographyDeferred.completedOrNull())
                            }
                        },
                        profileByName = artistRepository::profileFor
                    )
                }
                val profile = profileDeferred.await()
                if (!isActive) return@coroutineScope
                if (profile == null) {
                    biographyDeferred.cancel()
                    _state.update {
                        it.copy(
                            artistLoading = false,
                            artistError = ARTIST_PROFILE_UNAVAILABLE_ERROR,
                            artistProfile = null
                        )
                    }
                    return@coroutineScope
                }
                val initialBiography = biographyDeferred.completedOrNull()
                    ?: withTimeoutOrNull(ARTIST_INITIAL_BIOGRAPHY_WAIT_MS) { biographyDeferred.await() }
                val initialProfile = initialBiography?.let { biography ->
                    artistRepository.mergeBiography(profile, biography)
                } ?: profile
                _state.update {
                    it.copy(
                        artistLoading = false,
                        artistError = null,
                        artistProfile = initialProfile
                    )
                }
                refreshArtistMotionArtwork(initialProfile, keepCurrent = true)
                initialBiography?.let {
                    startArtistLore(initialProfile)
                } ?: run {
                    artistLoreJob?.cancel()
                    artistLoreJob = launchArtistLoreAwait(profile, biographyDeferred)
                }
            }
        }
    }

    private fun artistPlaceholder(browseId: String, name: String, artworkUrl: String): ArtistProfile? {
        if (browseId.isBlank()) return null
        val artwork = artworkUrl.trim()
        val accent = artistRepository.accentFor(browseId, name)
        return ArtistProfile(
            browseId = browseId,
            name = name,
            subscribers = "",
            monthlyListeners = "",
            thumbnailUrl = artwork,
            bannerUrl = artwork,
            topSongs = emptyList(),
            albums = emptyList(),
            singles = emptyList(),
            accentStart = accent.first,
            accentEnd = accent.second
        )
    }

    private fun publishArtistPreview(preview: ArtistProfile, requestKey: String, biography: ArtistBiography?) {
        var published = false
        _state.update { current ->
            published = false
            if (!current.showArtist || !current.artistLoading || current.artistListStateKey != requestKey) return@update current
            if (current.artistProfile != null && current.artistProfile !== artistPlaceholder) return@update current
            published = true
            current.copy(artistProfile = biography?.let { artistRepository.mergeBiography(preview, it) } ?: preview)
        }
        if (published && preview.topSongs.isNotEmpty()) {
            viewModelScope.launch { refreshArtistMotionArtwork(preview, keepCurrent = true) }
        }
    }

    private fun launchArtistLoreAwait(
        profile: ArtistProfile,
        biographyDeferred: Deferred<ArtistBiography?>
    ): Job {
        return viewModelScope.launch {
            runCatchingPreservingCancellation { biographyDeferred.await() }.getOrNull()?.let { biography ->
                _state.update { current ->
                    val visible = current.artistProfile ?: return@update current
                    if (!current.showArtist || !sameArtistProfile(visible, profile)) return@update current
                    current.copy(artistProfile = artistRepository.mergeBiography(visible, biography))
                }
            }
            val visible = _state.value.artistProfile ?: return@launch
            if (!_state.value.showArtist || !sameArtistProfile(visible, profile)) return@launch
            artistLoreJob = launchArtistLoreCollection(visible)
        }
    }

    private fun startArtistLore(profile: ArtistProfile) {
        artistLoreJob?.cancel()
        artistLoreJob = launchArtistLoreCollection(profile)
    }

    private fun launchArtistLoreCollection(profile: ArtistProfile): Job {
        return viewModelScope.launch {
            artistRepository.observeBiography(profile).collectLatest { biography ->
                _state.update { current ->
                    val visible = current.artistProfile ?: return@update current
                    if (!current.showArtist || !sameArtistProfile(visible, profile)) return@update current
                    current.copy(artistProfile = artistRepository.mergeBiography(visible, biography))
                }
            }
        }
    }

    private fun sameArtistProfile(left: ArtistProfile, right: ArtistProfile): Boolean {
        return if (right.browseId.isNotBlank()) {
            left.browseId.equals(right.browseId, ignoreCase = true)
        } else {
            left.name.equals(right.name, ignoreCase = true)
        }
    }

    fun closeArtist() {
        artistJob?.cancel()
        artistLoreJob?.cancel()
        artistMotionJob?.cancel()
        if (restoreDetailPage()) return
        _state.update {
            it.copy(
                showArtist = false,
                artistLoading = false,
                artistError = null,
                artistMotionArtwork = null,
                showAlbum = false,
                detailReturnTarget = DetailReturnTarget.None
            )
        }
    }

    fun openAlbum(album: AlbumHit) {
        openAlbumInternal(album, DetailReturnTarget.None)
    }

    fun openReleaseRadarEntry(entry: ReleaseRadarEntry) {
        val album = releaseRadarAlbumHit(entry)
        if (album != null) {
            openAlbum(album)
        } else {
            searchNow(releaseRadarSearchQuery(entry))
        }
    }

    private fun openAlbumInternal(album: AlbumHit, returnTarget: DetailReturnTarget) {
        playerReturnDetail = null
        albumJob?.cancel()
        albumMotionJob?.cancel()
        if (returnTarget != DetailReturnTarget.Artist) {
            artistJob?.cancel()
            artistLoreJob?.cancel()
            artistMotionJob?.cancel()
        }
        val previous = _state.value
        val current = previous.albumDetail
        val sameAlbum = current != null && current.album.title.equals(album.title, ignoreCase = true) && current.album.artist.equals(album.artist, ignoreCase = true)
        val keepsArtistParent = returnTarget == DetailReturnTarget.Artist && previous.showArtist
        if (previous.showAlbum && current != null && !sameAlbum) {
            pushDetailPage(DetailPage.AlbumPage(current))
        } else if (!keepsArtistParent && previous.showArtist && previous.artistProfile != null) {
            pushDetailPage(
                DetailPage.ArtistPage(
                    profile = previous.artistProfile,
                    listStateKey = previous.artistListStateKey.ifBlank {
                        nextArtistListStateKey(previous.artistProfile.browseId)
                    }
                )
            )
        }
        _state.update { state ->
            val keepArtistParent = returnTarget == DetailReturnTarget.Artist && state.showArtist
            state.copy(
                showAlbum = true,
                albumLoading = true,
                albumError = null,
                albumDetail = if (sameAlbum) current else AlbumDetail(album, "", emptyList()),
                albumMotionArtwork = if (sameAlbum) state.albumMotionArtwork else null,
                showArtist = keepArtistParent,
                artistLoading = if (keepArtistParent) state.artistLoading else false,
                artistError = if (keepArtistParent) state.artistError else null,
                openPlaylist = null,
                detailReturnTarget = if (keepArtistParent) DetailReturnTarget.Artist else DetailReturnTarget.None
            )
        }
        albumJob = viewModelScope.launch {
            val languageCode = _state.value.languageCode
            val providerDetail = runCatching { repository.albumDetail(album, languageCode) }.getOrNull()
            if (!isActive) return@launch
            val detail = if (providerDetail?.tracks.isNullOrEmpty()) {
                appleCatalogAlbumDetail(album, languageCode) ?: providerDetail
            } else {
                providerDetail
            }
            if (!isActive) return@launch
            if (detail == null || detail.tracks.isEmpty()) {
                _state.update {
                    it.copy(
                        albumLoading = false,
                        albumError = DerbisStrings.forCode(it.languageCode).albumTracksUnavailable,
                        albumDetail = detail ?: AlbumDetail(album, "", emptyList())
                    )
                }
                return@launch
            }
            _state.update {
                it.copy(
                    albumLoading = false,
                    albumError = null,
                    albumDetail = detail,
                    tracks = mergeTracks(detail.tracks, it.tracks),
                    searchResults = detail.tracks.take(12),
                    cacheReport = repository.cacheReport()
                )
            }
            refreshAlbumMotionArtwork(detail)
            launch {
                val description = runCatching {
                    repository.resolveAlbumDescription(detail, languageCode)
                }.getOrNull()?.trim().orEmpty()
                if (!isActive || description.isBlank() || description == detail.description) return@launch
                _state.update { currentState ->
                    val shownDetail = currentState.albumDetail ?: return@update currentState
                    val sameBrowseId = detail.album.browseId.isNotBlank() &&
                        shownDetail.album.browseId.equals(detail.album.browseId, ignoreCase = true)
                    val sameIdentity = shownDetail.album.title.equals(detail.album.title, ignoreCase = true) &&
                        shownDetail.album.artist.equals(detail.album.artist, ignoreCase = true)
                    if (!currentState.showAlbum || (!sameBrowseId && !sameIdentity)) currentState
                    else currentState.copy(albumDetail = shownDetail.copy(description = description))
                }
            }
            recordSmartAlbumOpen(detail.album)
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
                DerbisArtworkCache.preloadPriority(getApplication<Application>().applicationContext, detail.tracks, 8)
                refreshOfficialMetadataBatch(detail.tracks, 12)
            }
        }
    }

    private suspend fun appleCatalogAlbumDetail(album: AlbumHit, languageCode: String): AlbumDetail? {
        val (storefront, albumId) = com.yasuda.derbis.data.apple.AppleCatalogIds.albumFromUrl(album.canonicalUrl) ?: return null
        val collection = com.yasuda.derbis.data.apple.AppleMusicEditorialRepository.get(getApplication<Application>())
            .album(storefront, albumId, languageCode) ?: return null
        val tracks = collection.tracks.map { track -> track.copy(album = track.album.ifBlank { album.title }) }
        return AlbumDetail(
            album = album.copy(thumbnailUrl = album.thumbnailUrl.ifBlank { collection.artworkUrl }),
            description = collection.description,
            tracks = tracks
        )
    }

    fun closeAlbum() {
        albumJob?.cancel()
        albumMotionJob?.cancel()
        val current = _state.value
        if (current.detailReturnTarget == DetailReturnTarget.Artist && current.showArtist) {
            _state.update {
                it.copy(
                    showAlbum = false,
                    albumLoading = false,
                    albumError = null,
                    albumMotionArtwork = null,
                    showArtist = true,
                    detailReturnTarget = DetailReturnTarget.None
                )
            }
            return
        }
        if (restoreDetailPage()) return
        _state.update {
            it.copy(
                showAlbum = false,
                albumLoading = false,
                albumError = null,
                albumMotionArtwork = null,
                showArtist = false,
                detailReturnTarget = DetailReturnTarget.None
            )
        }
    }

    fun openPlayerScreen() {
        playerReturnDetail = playerReturnDetailOf(_state.value)
        albumJob?.cancel()
        playlistHitJob?.cancel()
        artistJob?.cancel()
        artistLoreJob?.cancel()
        cancelPageMotion()
        detailBackStack.clear()
        _state.update {
            it.copy(
                showAlbum = false,
                showArtist = false,
                openPlaylist = null,
                playlistHitPreview = null,
                albumLoading = false,
                artistLoading = false,
                albumMotionArtwork = null,
                artistMotionArtwork = null,
                detailReturnTarget = DetailReturnTarget.None
            )
        }
        moveToTab(DerbisTab.Player, rememberCurrent = true)
        _state.value.currentTrack?.let(::refreshMotionArtworkAround)
    }

    private fun playerReturnDetailOf(state: DerbisUiState): PlayerReturnDetail? {
        val detailVisible = state.showAlbum || state.showArtist ||
            state.openPlaylist != null || state.playlistHitPreview != null
        return if (detailVisible) {
            PlayerReturnDetail(
                flags = DetailFlags(
                    showAlbum = state.showAlbum,
                    showArtist = state.showArtist,
                    albumLoading = state.albumLoading,
                    artistLoading = state.artistLoading
                ),
                openPlaylistId = state.openPlaylist?.id,
                playlistHitPreview = state.playlistHitPreview,
                detailReturnTarget = state.detailReturnTarget,
                backStack = detailBackStack.toList()
            )
        } else {
            null
        }
    }

    fun revealPlayerReturnDetail() = restorePlayerReturnDetail()

    private fun restorePlayerReturnDetail() {
        val saved = playerReturnDetail ?: return
        playerReturnDetail = null
        val current = _state.value
        val detailVisible = current.showAlbum || current.showArtist ||
            current.openPlaylist != null || current.playlistHitPreview != null
        if (detailVisible) return
        detailBackStack.clear()
        saved.backStack.forEach(detailBackStack::addLast)
        _state.update { state ->
            state.copy(
                showAlbum = saved.flags.showAlbum,
                showArtist = saved.flags.showArtist,
                openPlaylist = saved.openPlaylistId?.let { id -> state.playlists.firstOrNull { it.id == id } },
                playlistHitPreview = saved.playlistHitPreview,
                detailReturnTarget = saved.detailReturnTarget
            )
        }
        resumeRestoredDetailLoads(saved)
        refreshPageMotionArtwork()
    }

    private fun resumeRestoredDetailLoads(saved: PlayerReturnDetail) {
        val restored = _state.value
        if (saved.flags.showArtist) {
            restored.artistProfile?.let { profile ->
                if (saved.flags.artistLoading) {
                    openArtistReference(profile.name, profile.browseId, profile.thumbnailUrl)
                } else {
                    startArtistLore(profile)
                }
            }
        }
        if (saved.flags.showAlbum && saved.flags.albumLoading) {
            restored.albumDetail?.album?.let { album -> openAlbumInternal(album, saved.detailReturnTarget) }
        }
        saved.playlistHitPreview?.takeIf { it.loading }?.let { preview -> openPlaylistHit(preview.hit) }
    }

    fun playAlbumSong(track: Track) {
        val detail = _state.value.albumDetail ?: return
        playFrom(detail.tracks, track, loopOnCompletion = true)
    }

    fun playCurrentAlbum() {
        val detail = _state.value.albumDetail ?: return
        if (detail.tracks.isEmpty()) return
        playFrom(detail.tracks, detail.tracks.first(), loopOnCompletion = true)
    }

    fun shuffleCurrentAlbum() {
        val detail = _state.value.albumDetail ?: return
        if (detail.tracks.isEmpty() || _state.value.jam.role == JamRole.Guest) return
        if (!queueEngine.state.value.shuffleEnabled) queueEngine.setShuffle(true)
        playFrom(detail.tracks, detail.tracks.random(), loopOnCompletion = true)
    }

    fun exportCurrentAlbum() {
        val detail = _state.value.albumDetail ?: return
        startBatchDownload(
            kind = BatchDownloadKind.Album,
            canonicalId = detail.album.browseId.ifBlank { detail.album.audioPlaylistId },
            title = detail.album.title,
            artworkUrl = detail.album.thumbnailUrl,
            tracks = detail.tracks
        )
    }

    fun exportAlbumHit(album: AlbumHit) {
        viewModelScope.launch {
            val detail = runCatchingPreservingCancellation {
                providerRouter.albumDetail(album, _state.value.languageCode)
            }.onFailure { Timber.w(it, "album batch download lookup failed") }.getOrNull()
            val tracks = detail?.tracks.orEmpty()
            if (tracks.isEmpty()) {
                _state.update { it.copy(offlineExportMessage = albumBatchUnavailableMessage()) }
                return@launch
            }
            startBatchDownload(
                kind = BatchDownloadKind.Album,
                canonicalId = album.browseId.ifBlank { album.audioPlaylistId },
                title = album.title,
                artworkUrl = album.thumbnailUrl,
                tracks = tracks
            )
        }
    }

    fun exportOpenPlaylist() {
        val playlist = _state.value.openPlaylist ?: return
        startBatchDownload(
            kind = BatchDownloadKind.Playlist,
            canonicalId = playlist.id,
            title = playlist.name,
            artworkUrl = playlist.coverUrl,
            tracks = playlist.tracks
        )
    }

    fun exportPlaylistHit(playlist: PlaylistHit) {
        val playlistId = playlist.playlistId.ifBlank { return }
        viewModelScope.launch {
            val detail = runCatchingPreservingCancellation {
                providerRouter.playlist(playlistId, _state.value.languageCode, REMOTE_PLAYLIST_TRACK_LIMIT)
            }.onFailure { Timber.w(it, "playlist batch download lookup failed") }.getOrNull()
            val tracks = detail?.tracks.orEmpty()
            if (tracks.isEmpty()) {
                _state.update { it.copy(offlineExportMessage = playlistBatchUnavailableMessage()) }
                return@launch
            }
            startBatchDownload(
                kind = BatchDownloadKind.Playlist,
                canonicalId = playlistId,
                title = playlist.title.ifBlank { detail?.title.orEmpty() },
                artworkUrl = playlist.thumbnailUrl.ifBlank { detail?.thumbnailUrl.orEmpty() },
                tracks = tracks
            )
        }
    }

    fun playPlaylistHit(playlist: PlaylistHit) {
        val playlistId = playlist.playlistId.ifBlank { return }
        viewModelScope.launch {
            val detail = runCatchingPreservingCancellation {
                providerRouter.playlist(playlistId, _state.value.languageCode, REMOTE_PLAYLIST_TRACK_LIMIT)
            }.onFailure { Timber.w(it, "playlist playback lookup failed") }.getOrNull()
            val tracks = detail?.tracks.orEmpty()
            if (tracks.isEmpty()) {
                _state.update { it.copy(searchError = playlistBatchUnavailableMessage()) }
                return@launch
            }
            _state.update { it.copy(tracks = mergeTracks(it.tracks, tracks)) }
            playFrom(tracks, tracks.first())
        }
    }

    fun openPlaylistHit(playlist: PlaylistHit) {
        playerReturnDetail = null
        val playlistId = playlist.playlistId.ifBlank { return }
        playlistHitJob?.cancel()
        _state.update { it.copy(playlistHitPreview = PlaylistHitPreview(hit = playlist)) }
        playlistHitJob = viewModelScope.launch {
            val detail = runCatchingPreservingCancellation {
                providerRouter.playlist(playlistId, _state.value.languageCode, REMOTE_PLAYLIST_PREVIEW_TRACK_LIMIT)
            }.onFailure { Timber.w(it, "playlist preview lookup failed") }.getOrNull()
            val tracks = detail?.tracks.orEmpty()
            _state.update { current ->
                val resolved = current.playlistHitPreview?.resolvedWith(
                    playlistId = playlistId,
                    author = detail?.author.orEmpty(),
                    thumbnailUrl = detail?.thumbnailUrl.orEmpty(),
                    tracks = tracks
                )
                if (resolved == null) current else current.copy(playlistHitPreview = resolved)
            }
        }
    }

    fun openApplePlaylist(playlist: PlaylistHit, storefront: String) {
        playerReturnDetail = null
        val playlistId = playlist.playlistId.ifBlank { return }
        playlistHitJob?.cancel()
        _state.update { it.copy(playlistHitPreview = PlaylistHitPreview(hit = playlist)) }
        playlistHitJob = viewModelScope.launch {
            val collection = runCatchingPreservingCancellation {
                com.yasuda.derbis.data.apple.AppleMusicEditorialRepository.get(getApplication<Application>())
                    .playlist(storefront, playlistId, _state.value.languageCode)
            }.onFailure { Timber.w(it, "Apple playlist preview lookup failed") }.getOrNull()
            _state.update { current ->
                val resolved = current.playlistHitPreview?.resolvedWith(
                    playlistId = playlistId,
                    author = collection?.curator.orEmpty(),
                    thumbnailUrl = collection?.artworkUrl.orEmpty(),
                    tracks = collection?.tracks.orEmpty()
                )
                if (resolved == null) current else current.copy(playlistHitPreview = resolved)
            }
        }
    }

    fun closePlaylistHit() {
        playlistHitJob?.cancel()
        playlistHitJob = null
        _state.update { it.copy(playlistHitPreview = null) }
    }

    fun playOpenPlaylistHit(from: Track? = null, shuffled: Boolean = false) {
        val tracks = _state.value.playlistHitPreview?.tracks.orEmpty()
        if (tracks.isEmpty()) return
        _state.update { it.copy(tracks = mergeTracks(it.tracks, tracks)) }
        val queue = if (shuffled) tracks.shuffled() else tracks
        playFrom(queue, from ?: queue.first())
    }

    fun exportOpenPlaylistHit() {
        val preview = _state.value.playlistHitPreview ?: return
        if (preview.tracks.isEmpty()) return
        startBatchDownload(
            kind = BatchDownloadKind.Playlist,
            canonicalId = preview.hit.playlistId,
            title = preview.hit.title,
            artworkUrl = preview.hit.thumbnailUrl,
            tracks = preview.tracks
        )
    }

    fun retryBatchDownload(batchKey: String) {
        if (batchKey.isBlank()) return
        viewModelScope.launch {
            val appContext = getApplication<Application>().applicationContext
            withContext(Dispatchers.IO) {
                offlineDownloadTasksDao.batchTasks(batchKey)
                    .filter { it.state == "FAILED" }
                    .forEach { task ->
                        OfflineExportWorker.enqueue(
                            context = appContext,
                            trackId = task.taskKey,
                            trackPayload = task.payload,
                            batch = OfflineDownloadBatchRef(
                                key = task.batchKey,
                                title = task.batchTitle,
                                kind = task.batchKind,
                                artworkUrl = task.batchArtworkUrl,
                                position = task.batchPosition
                            )
                        )
                    }
            }
        }
    }

    fun cancelBatchDownload(batchKey: String) {
        if (batchKey.isBlank()) return
        viewModelScope.launch {
            val appContext = getApplication<Application>().applicationContext
            withContext(Dispatchers.IO) {
                offlineDownloadTasksDao.batchTasks(batchKey)
                    .filter { it.state in ACTIVE_DOWNLOAD_STATES }
                    .forEach { task ->
                        runCatchingPreservingCancellation { OfflineExportWorker.cancel(appContext, task.taskKey) }
                            .onFailure { Timber.w(it, "batch child cancel failed") }
                    }
                offlineDownloadTasksDao.deleteBatch(batchKey)
            }
        }
    }

    private fun startBatchDownload(
        kind: BatchDownloadKind,
        canonicalId: String,
        title: String,
        artworkUrl: String,
        tracks: List<Track>
    ) {
        val batchKey = batchDownloadKey(kind, canonicalId, title)
        if (batchKey.isBlank()) {
            exportTracksSequential(tracks, title)
            return
        }
        val currentState = _state.value
        val pending = tracks
            .filter { it.id.isNotBlank() || it.videoUrl.isNotBlank() || it.title.isNotBlank() }
            .distinctBy { downloadKeyFor(it) }
            .filterNot { track ->
                val existing = currentState.downloads.firstOrNull { it.trackId == track.id }
                existing?.ownership != DownloadOwnership.SMART_OFFLINE &&
                    currentState.downloadSettings.shouldSkipExistingDownload(
                    trackId = track.id,
                    downloadedTrackIds = currentState.downloadedTrackIds
                )
            }
        val strings = DerbisStrings.forCode(currentState.languageCode)
        if (pending.isEmpty()) {
            _state.update { it.copy(offlineExportMessage = strings.alreadyOffline) }
            return
        }
        viewModelScope.launch {
            val appContext = getApplication<Application>().applicationContext
            _state.update { it.copy(offlineExportMessage = strings.downloadsInProgress) }
            pending.forEachIndexed { index, track ->
                val downloadKey = downloadKeyFor(track)
                val enqueued = runCatchingPreservingCancellation {
                    withContext(Dispatchers.IO) {
                        OfflineExportWorker.enqueue(
                            context = appContext,
                            trackId = downloadKey,
                            trackPayload = TrackPayloadCodec.encode(track),
                            batch = OfflineDownloadBatchRef(
                                key = batchKey,
                                title = title,
                                kind = kind.name,
                                artworkUrl = artworkUrl,
                                position = index
                            )
                        )
                    }
                }.onFailure { error -> Timber.e(error, "batch download enqueue failed") }
                if (enqueued.isSuccess) recordSmartDownload(track)
            }
        }
    }

    private fun albumBatchUnavailableMessage(): String =
        DerbisStrings.forCode(_state.value.languageCode).albumTracksUnavailable

    private fun playlistBatchUnavailableMessage(): String =
        DerbisStrings.forCode(_state.value.languageCode).playlistEmpty

    fun exportTracks(tracks: List<Track>, label: String = "Selezione offline") {
        exportTracksSequential(tracks, label)
    }

    private fun exportTracksSequential(tracks: List<Track>, label: String) {
        val currentState = _state.value
        val pending = tracks
            .filter { it.id.isNotBlank() || it.videoUrl.isNotBlank() || it.title.isNotBlank() }
            .distinctBy { downloadKeyFor(it) }
            .filterNot { track ->
                val existing = currentState.downloads.firstOrNull { it.trackId == track.id }
                existing?.ownership != DownloadOwnership.SMART_OFFLINE &&
                    currentState.downloadSettings.shouldSkipExistingDownload(
                    trackId = track.id,
                    downloadedTrackIds = currentState.downloadedTrackIds
                )
            }
        if (pending.isEmpty()) {
            _state.update { it.copy(offlineExportMessage = "Già tutto offline") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(offlineExportMessage = "$label in coda: ${pending.size} brani") }
            pending.forEachIndexed { index, track ->
                if (index > 0) delay(220L)
                exportTrack(track)
            }
        }
    }

    fun playArtistSong(track: Track) {
        val profile = _state.value.artistProfile ?: return
        playFrom(profile.topSongs, track)
    }

    private fun tryPromoteSmartDownload(track: Track): Boolean {
        val smartDownload = _state.value.downloads.firstOrNull { download ->
            download.trackId == track.id && download.ownership == DownloadOwnership.SMART_OFFLINE
        } ?: return false
        viewModelScope.launch {
            val promoted = withContext(Dispatchers.IO) {
                SmartOfflineOwnershipGate.withLock {
                    downloadedTracksDao.promoteToManual(smartDownload.id) > 0
                }
            }
            if (promoted) {
                _state.update { current ->
                    current.copy(
                        downloads = current.downloads.map { download ->
                            if (download.id == smartDownload.id) {
                                download.copy(ownership = DownloadOwnership.MANUAL)
                            } else {
                                download
                            }
                        },
                        offlineExportMessage =
                            "${DerbisStrings.forCode(current.languageCode).smartOfflineCopy().protectedManual}: ${track.title}"
                    )
                }
            }
        }
        return true
    }

    fun exportTrack(track: Track) {
        if (tryPromoteSmartDownload(track)) return
        val downloadKey = downloadKeyFor(track)
        if (downloadKey in _state.value.downloadingTrackIds || !activeDownloadKeys.add(downloadKey)) {
            _state.update { it.copy(offlineExportMessage = "Download già in corso: ${track.title}") }
            return
        }
        val currentState = _state.value
        if (currentState.downloadSettings.shouldSkipExistingDownload(track.id, currentState.downloadedTrackIds)) {
            activeDownloadKeys.remove(downloadKey)
            _state.update { it.copy(offlineExportMessage = "Già scaricato: ${track.title}") }
            return
        }
        val downloadTitle = track.title.ifBlank { "brano" }
        activeDownloadTitles[downloadKey] = downloadTitle
        activeDownloadTracks[downloadKey] = track
        _state.update {
            it.copy(
                isOfflineExporting = true,
                offlineExportMessage = null,
                downloadingTrackIds = it.downloadingTrackIds + downloadKey,
                downloadProgressByTrackId = it.downloadProgressByTrackId + (downloadKey to 1),
                downloadTitleByTrackId = it.downloadTitleByTrackId + (downloadKey to downloadTitle)
            )
        }
        viewModelScope.launch {
            val result = runCatching {
                val appContext = getApplication<Application>().applicationContext
                val payload = TrackPayloadCodec.encode(track)
                val workId = withContext(Dispatchers.IO) {
                    OfflineExportWorker.enqueue(appContext, downloadKey, payload)
                }
                val workManager = WorkManager.getInstance(appContext)
                var finished: WorkInfo? = null
                while (isActive && finished == null) {
                    val info = withContext(Dispatchers.IO) { workManager.getWorkInfoById(workId).get() }
                    if (info != null && info.state.isFinished) {
                        finished = info
                    } else {
                        info?.let { updateDownloadProgress(downloadKey, it.progress.getInt(OfflineExportWorker.KEY_PROGRESS, 0)) }
                        delay(500L)
                    }
                }
                finished ?: throw CancellationException("Offline export observation cancelled")
            }
            result.onSuccess { workInfo ->
                when (workInfo.state) {
                    WorkInfo.State.SUCCEEDED -> handleOfflineExportSuccess(workInfo, downloadKey)
                    WorkInfo.State.FAILED -> {
                        val reason = workInfo.outputData.getString(OfflineExportWorker.KEY_ERROR)
                        if (reason == OfflineExportWorker.ERROR_SUPERSEDED) {
                            handleOfflineExportStopped(downloadKey)
                        } else {
                            handleOfflineExportFailure(cleanUserError(reason), downloadKey)
                        }
                    }
                    WorkInfo.State.CANCELLED -> handleOfflineExportStopped(downloadKey)
                    else -> handleOfflineExportFailure("Esportazione non riuscita", downloadKey)
                }
            }.onFailure { error ->
                if (error is CancellationException) {
                    activeDownloadKeys.remove(downloadKey)
                    activeDownloadTracks.remove(downloadKey)
                    activeDownloadTitles.remove(downloadKey)
                    _state.update {
                        it.copy(
                            downloadingTrackIds = it.downloadingTrackIds - downloadKey,
                            downloadProgressByTrackId = it.downloadProgressByTrackId - downloadKey,
                            downloadTitleByTrackId = it.downloadTitleByTrackId - downloadKey
                        )
                    }
                    throw error
                }
                Timber.e(error, "Offline export work failed")
                handleOfflineExportFailure(cleanUserError(error), downloadKey)
            }
        }
    }

    fun deleteDownload(download: DownloadedTrack) {
        deleteDownloads(listOf(download))
    }

    fun deleteTrackDownload(trackId: String) {
        if (trackId.isBlank()) return
        deleteDownloads(_state.value.downloads.filter { it.trackId == trackId })
    }

    fun deleteDownloads(downloads: List<DownloadedTrack>) {
        val uniqueDownloads = downloads.distinctBy { it.id }
        if (uniqueDownloads.isEmpty()) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                var deleted = 0
                val failed = mutableListOf<String>()
                uniqueDownloads.forEach { download ->
                    if (deleteDownloadedMedia(download)) {
                        runCatching { downloadedTracksDao.deleteById(download.id) }
                            .onSuccess {
                                downloadedMediaSizeCache.remove(download.uri)
                                deleted++
                            }
                            .onFailure { failed += download.title }
                    } else {
                        failed += download.title
                    }
                }
                deleted to failed
            }
            val (deleted, failed) = result
            _state.update { current ->
                current.copy(
                    offlineExportMessage = when {
                        failed.isEmpty() -> "Eliminati dal dispositivo: $deleted"
                        deleted > 0 -> "Eliminati $deleted file; ${failed.size} non rimossi"
                        else -> "Impossibile eliminare i file selezionati"
                    }
                )
            }
        }
    }

    private fun handleOfflineExportSuccess(workInfo: WorkInfo, trackId: String) {
        activeDownloadKeys.remove(trackId)
        val completedTrack = activeDownloadTracks.remove(trackId)
        activeDownloadTitles.remove(trackId)
        val fileName = workInfo.outputData.getString(OfflineExportWorker.KEY_FILE_NAME).orEmpty()
        val destinationLabel = workInfo.outputData.getString(OfflineExportWorker.KEY_DESTINATION_LABEL).orEmpty().ifBlank { "Music/Derbis" }
        val embedded = workInfo.outputData.getBoolean(OfflineExportWorker.KEY_EMBEDDED_METADATA, false)
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        completedTrack?.let { recordSmartDownload(it) }
        _state.update {
            it.copy(
                isOfflineExporting = it.downloadingTrackIds.size > 1,
                offlineExportMessage = strings.formatOfflineExportSaved(
                    destination = destinationLabel,
                    fileName = fileName,
                    embeddedMetadata = embedded
                ),
                embeddedMetadataWriterReady = offlineExporter.embeddedMetadataWriterReady,
                downloadingTrackIds = it.downloadingTrackIds - trackId,
                downloadProgressByTrackId = it.downloadProgressByTrackId - trackId,
                downloadTitleByTrackId = it.downloadTitleByTrackId - trackId
            )
        }
    }

    private fun handleOfflineExportStopped(trackId: String) {
        activeDownloadKeys.remove(trackId)
        activeDownloadTracks.remove(trackId)
        activeDownloadTitles.remove(trackId)
        _state.update {
            it.copy(
                isOfflineExporting = it.downloadingTrackIds.size > 1,
                downloadingTrackIds = it.downloadingTrackIds - trackId,
                downloadProgressByTrackId = it.downloadProgressByTrackId - trackId,
                downloadTitleByTrackId = it.downloadTitleByTrackId - trackId
            )
        }
    }

    private fun handleOfflineExportFailure(message: String?, trackId: String) {
        activeDownloadKeys.remove(trackId)
        activeDownloadTracks.remove(trackId)
        activeDownloadTitles.remove(trackId)
        _state.update {
            it.copy(
                isOfflineExporting = it.downloadingTrackIds.size > 1,
                offlineExportMessage = cleanUserError(message),
                embeddedMetadataWriterReady = offlineExporter.embeddedMetadataWriterReady,
                downloadingTrackIds = it.downloadingTrackIds - trackId,
                downloadProgressByTrackId = it.downloadProgressByTrackId - trackId,
                downloadTitleByTrackId = it.downloadTitleByTrackId - trackId
            )
        }
    }


    private fun cleanPlaybackError(error: Throwable): String {
        if (error is com.yasuda.derbis.data.collections.PersonalCollectionUnavailableException) {
            return com.yasuda.derbis.ui.i18n.DerbisPersonalCollectionCatalog.forCode(_state.value.languageCode)
                .error(com.yasuda.derbis.data.collections.CollectionSyncError.NotFound)
        }
        if (error is TimeoutCancellationException) {
            return DerbisStrings.forCode(_state.value.languageCode)
                .localizeUserError("timeout", youtubePlayback = true)
        }
        return cleanPlaybackError(error.message)
    }

    private fun cleanPlaybackError(message: String?): String {
        return DerbisStrings.forCode(_state.value.languageCode)
            .localizeUserError(message, youtubePlayback = true)
    }

    private fun cleanUserError(error: Throwable): String {
        if (error is TimeoutCancellationException) {
            return DerbisStrings.forCode(_state.value.languageCode).localizeUserError("timeout")
        }
        return cleanUserError(error.message)
    }

    private fun cleanUserError(message: String?): String {
        personalCollectionErrorMessage(message)?.let { return it }
        return DerbisStrings.forCode(_state.value.languageCode).localizeUserError(message)
    }

    private fun personalCollectionErrorMessage(message: String?): String? {
        val collectionStrings = com.yasuda.derbis.ui.i18n.DerbisPersonalCollectionCatalog.forCode(_state.value.languageCode)
        return when (message) {
            com.yasuda.derbis.player.offline.PERSONAL_COLLECTION_STREAM_ONLY -> collectionStrings.streamOnly
            com.yasuda.derbis.player.offline.PERSONAL_COLLECTION_NOT_AUDIO -> collectionStrings.notAudio
            com.yasuda.derbis.player.offline.PERSONAL_COLLECTION_TOO_LARGE ->
                collectionStrings.error(com.yasuda.derbis.data.collections.CollectionSyncError.TooLarge)
            else -> null
        }
    }

    private fun updateDownloadProgress(trackId: String, progress: Int) {
        _state.update {
            if (trackId !in it.downloadingTrackIds) {
                it
            } else {
                val safeProgress = monotonicDownloadProgress(it.downloadProgressByTrackId[trackId], progress)
                it.copy(
                    downloadProgressByTrackId = it.downloadProgressByTrackId + (trackId to safeProgress)
                )
            }
        }
    }

    private fun downloadKeyFor(track: Track): String {
        val raw = track.id.ifBlank { track.videoUrl.ifBlank { "${track.artist}:${track.title}" } }
        return raw.ifBlank { "unknown-${track.hashCode()}" }
    }

    fun clearOfflineExportMessage() {
        _state.update { it.copy(offlineExportMessage = null) }
    }

    fun handleSharedMedia(request: SharedMediaRequest) {
        when (request.kind) {
            SharedMediaKind.ExternalPlaylist -> {
                playlistImport.open(request.url)
                return
            }
            SharedMediaKind.PlaylistFile -> {
                playlistImport.open()
                runCatching { android.net.Uri.parse(request.url) }.getOrNull()?.let(::importPlaylistFile)
                return
            }
            else -> Unit
        }
        if (_state.value.sharedMediaPreview?.request?.key == request.key && _state.value.sharedMediaPreview?.loading == true) return
        sharedMediaJob?.cancel()
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        _state.update {
            it.copy(
                sharedMediaPreview = SharedMediaPreview(
                    request = request,
                    title = when (request.kind) {
                        SharedMediaKind.BulkLinks -> bulkLinkCaptureCopy(_state.value.languageCode).title
                        SharedMediaKind.Playlist -> strings.loadingSharedPlaylist
                        SharedMediaKind.Album -> strings.loadingSharedAlbum
                        SharedMediaKind.Artist, SharedMediaKind.Channel -> strings.loadingSharedArtist
                        else -> strings.openingSharedContent
                    },
                    subtitle = if (request.kind == SharedMediaKind.BulkLinks) {
                        bulkLinkCaptureCopy(_state.value.languageCode).resolving(request.bulkDetected)
                    } else {
                        request.url.ifBlank { request.query }
                    },
                    thumbnailUrl = "",
                    tracks = emptyList(),
                    loading = true
                )
            )
        }
        sharedMediaJob = viewModelScope.launch {
            val result = runCatching {
                sharedMediaResolver.resolve(request, _state.value.languageCode)
            }
            result.onSuccess { preview ->
                _state.update { it.copy(sharedMediaPreview = preview) }
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                Timber.w(error, "Shared media resolution failed")
                _state.update {
                    it.copy(
                        sharedMediaPreview = SharedMediaPreview(
                            request = request,
                            title = DerbisStrings.forCode(it.languageCode).sharedContentUnavailable,
                            subtitle = request.url.ifBlank { request.query },
                            thumbnailUrl = "",
                            tracks = emptyList(),
                            error = cleanUserError(error)
                        )
                    )
                }
            }
        }
    }

    fun saveSharedMediaAsPlaylist() {
        val preview = _state.value.sharedMediaPreview ?: return
        if (preview.request.kind != SharedMediaKind.BulkLinks) return
        val tracks = preview.tracks
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
            .distinctBy { it.id }
            .map { it.copy(streamUrl = "", videoStreamUrl = "") }
        if (tracks.isEmpty()) return
        dismissSharedMedia()
        viewModelScope.launch {
            val languageCode = _state.value.languageCode
            val locale = runCatching { java.util.Locale.forLanguageTag(languageCode) }.getOrDefault(java.util.Locale.ROOT)
            val date = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, locale).format(java.util.Date())
            val name = "${bulkLinkCaptureCopy(languageCode).playlistName} · $date"
            val message = try {
                val playlist = playlistStore.createWithTracks(name, tracks)
                loadPlaylists()
                playlistImportSuccessMessage(languageCode, tracks.size, tracks.size, playlist.name)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Bulk link playlist save failed")
                playlistImportFailureMessage(languageCode, PlaylistImportFailureKind.STORAGE, null)
            }
            _state.update { it.copy(offlineExportMessage = message) }
        }
    }

    fun dismissSharedMedia() {
        sharedMediaJob?.cancel()
        sharedMediaJob = null
        _state.update { it.copy(sharedMediaPreview = null) }
    }

    fun playSharedMedia() {
        val tracks = _state.value.sharedMediaPreview?.tracks.orEmpty()
        if (tracks.isEmpty()) return
        dismissSharedMedia()
        if (tracks.size == 1) play(tracks.first()) else playAll(tracks)
    }

    fun playNextSharedMedia() {
        val tracks = _state.value.sharedMediaPreview?.tracks.orEmpty()
        if (tracks.isEmpty()) return
        dismissSharedMedia()
        tracks.asReversed().forEach(::playNext)
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        _state.update {
            val message = if (tracks.size == 1) {
                "${strings.playNext}: ${tracks.first().title}"
            } else {
                "${strings.playNext}: ${strings.formatTrackCount(tracks.size)}"
            }
            it.copy(offlineExportMessage = message)
        }
    }

    fun queueSharedMedia() {
        val tracks = _state.value.sharedMediaPreview?.tracks.orEmpty()
        if (tracks.isEmpty()) return
        dismissSharedMedia()
        tracks.forEach(::addToQueue)
        val strings = DerbisStrings.forCode(_state.value.languageCode)
        _state.update {
            val message = if (tracks.size == 1) {
                "${strings.addToQueue}: ${tracks.first().title}"
            } else {
                "${strings.addToQueue}: ${strings.formatTrackCount(tracks.size)}"
            }
            it.copy(offlineExportMessage = message)
        }
    }

    fun downloadSharedMedia() {
        val tracks = _state.value.sharedMediaPreview?.tracks.orEmpty()
        if (tracks.isEmpty()) return
        dismissSharedMedia()
        exportTracksSequential(tracks, if (tracks.size == 1) "Brano condiviso" else "Contenuto condiviso")
    }

    fun openExploreZone(zone: ExploreZone) {
        selectExploreZone(zone)
        _state.update { current -> current.copy(exploreOpenRequest = zone.id) }
        selectTab(DerbisTab.Explore)
    }

    fun consumeExploreOpenRequest() {
        _state.update { current -> current.copy(exploreOpenRequest = null) }
    }

    fun selectTab(tab: DerbisTab) {
        moveToTab(tab, rememberCurrent = true)
        if (tab == DerbisTab.Player) {
            _state.value.currentTrack?.let(::refreshYoutubeEngagement)
        }
    }

    fun navigateBack(): Boolean {
        val snapshot = _state.value
        return when {
            snapshot.youtubeEngagement.comments.visible -> {
                closeYoutubeComments()
                true
            }
            snapshot.showUpdatePrompt -> {
                dismissUpdatePrompt()
                true
            }
            snapshot.showAlbum -> {
                closeAlbum()
                true
            }
            snapshot.showArtist -> {
                closeArtist()
                true
            }
            snapshot.showQueue -> {
                closeQueue()
                true
            }
            snapshot.showLyrics -> {
                closeLyrics()
                true
            }
            snapshot.showSettings -> {
                closeSettings()
                true
            }
            snapshot.selectedTab != DerbisTab.Home -> {
                val previous = previousTab(snapshot.selectedTab)
                moveToTab(previous, rememberCurrent = false)
                true
            }
            else -> false
        }
    }

    private fun moveToTab(tab: DerbisTab, rememberCurrent: Boolean) {
        val current = _state.value.selectedTab
        if (current == tab) return
        if (rememberCurrent) {
            tabBackStack.remove(tab)
            tabBackStack.remove(current)
            tabBackStack.addLast(current)
            while (tabBackStack.size > 8) {
                tabBackStack.removeFirst()
            }
        }
        _state.update { it.copy(selectedTab = tab) }
        preferences.setLastKnownTab(if (tab == DerbisTab.Player) current.name else tab.name)
        if (current == DerbisTab.Player) restorePlayerReturnDetail()
    }

    private fun previousTab(current: DerbisTab): DerbisTab {
        while (tabBackStack.isNotEmpty()) {
            val candidate = tabBackStack.removeLast()
            if (candidate != current) return candidate
        }
        return DerbisTab.Home
    }

    fun selectMood(mood: Mood) {
        moveToTab(DerbisTab.Home, rememberCurrent = true)
        _state.update { it.copy(selectedMood = mood) }
        searchMood(mood)
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query, searchError = null) }
        searchEngine.onQueryChanged(query, _state.value.languageCode)
    }

    fun searchNow() {
        searchNow(_state.value.query)
    }

    fun searchNow(query: String) {
        if (!isSearchableQuery(query)) return
        moveToTab(DerbisTab.Search, rememberCurrent = true)
        searchEngine.submit(query, _state.value.languageCode)
    }

    private fun applySearchSnapshot(snapshot: SearchSessionSnapshot) {
        val clean = snapshot.query
        val currentState = _state.value
        _state.update { current ->
            val strings = DerbisStrings.forCode(current.languageCode)
            current.copy(
                searchSuggestions = snapshot.suggestions,
                searchData = snapshot.results,
                searchResults = snapshot.results.songs,
                isSearching = snapshot.remoteLoading,
                searchPending = snapshot.pending,
                searchError = when (snapshot.failure) {
                    SearchFailure.Failed -> strings.searchFailed
                    SearchFailure.NoResults -> strings.formatNoSearchResults(clean)
                    SearchFailure.None -> null
                },
                searchFilter = snapshot.filter,
                searchSectionContinuations = snapshot.sectionContinuations,
                searchSectionLoading = snapshot.sectionLoading
            )
        }
    }

    private fun localSearchCandidates(): List<LocalSearchCandidate> {
        val snapshot = _state.value
        val cached = repository.cachedTracks()
        return buildList {
            fun addTracks(tracks: List<Track>, affinity: Int) {
                tracks.forEach { track -> add(LocalSearchCandidate(track, affinity)) }
            }
            addTracks(snapshot.recentSearches, LocalSearchAffinity.RECENT)
            addTracks(snapshot.recentListens, LocalSearchAffinity.LISTENED)
            addTracks(snapshot.favorites, LocalSearchAffinity.FAVORITE)
            addTracks(
                snapshot.localLibrary.catalog.songs.take(LOCAL_LIBRARY_SEARCH_CANDIDATE_LIMIT),
                LocalSearchAffinity.LOCAL_MEDIA
            )
            addTracks(snapshot.personalOrbitTracks, LocalSearchAffinity.ORBIT)
            addTracks(snapshot.queue, LocalSearchAffinity.QUEUE)
            addTracks(snapshot.tracks, LocalSearchAffinity.SESSION)
            snapshot.homeSections.forEach { section -> addTracks(section.tracks, LocalSearchAffinity.HOME) }
            addTracks(snapshot.charts, LocalSearchAffinity.CHARTS)
            addTracks(cached.takeLast(LOCAL_SEARCH_CACHE_CANDIDATE_LIMIT).asReversed(), LocalSearchAffinity.CACHE)
        }
    }

    private fun applyRemoteSearchTracks(tracks: List<Track>) {
        val queue = moodEngine.buildQueue(_state.value.selectedMood, tracks)
        val smartScore = calculateSmartScore(queue)
        val cacheReport = repository.cacheReport()
        _state.update {
            it.copy(
                tracks = mergeTracks(it.tracks, tracks),
                cacheReport = cacheReport,
                smartScore = smartScore
            )
        }
    }

    private fun prefetchSearchResults(tracks: List<Track>) {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        val plan = adaptivePlaybackPolicy.current(videoMode = false)
        DerbisArtworkCache.preloadHome(getApplication<Application>().applicationContext, tracks, if (plan.lowRam) 6 else 12)
        prefetchTop(tracks, if (plan.lowRam) 2 else 4)
    }

    private fun searchAlbumDeduplicationKey(album: AlbumHit): String =
        "${albumRecommendationTextKey(album.title)}|${albumRecommendationTextKey(album.artist)}"

    fun setSearchFilter(filter: SearchFilter) {
        searchEngine.selectFilter(filter)
    }

    fun loadMoreSearchSection(filter: SearchFilter) {
        searchEngine.loadMore(filter)
    }

    fun searchAlbum(album: AlbumHit) {
        openAlbum(album)
    }

    fun playAlbumRecommendations(albums: List<AlbumHit>) {
        val snapshot = albums.filter { it.query.isNotBlank() }.take(10)
        if (snapshot.isEmpty()) return
        viewModelScope.launch {
            val languageCode = _state.value.languageCode
            val playable = withContext(Dispatchers.IO) {
                snapshot.mapNotNull { album -> repository.searchOne(album.query, languageCode) }
                    .distinctBy { youtubePlayableTrack(it)?.id ?: it.id }
            }
            if (playable.isEmpty()) return@launch
            val mergedTracks = mergeTracks(playable, _state.value.tracks)
            _state.update {
                it.copy(
                    tracks = mergedTracks,
                    searchResults = playable.take(12),
                    cacheReport = repository.cacheReport(),
                    searchError = null
                )
            }
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
                DerbisArtworkCache.preloadHome(getApplication<Application>().applicationContext, playable, 10)
            }
            playFrom(playable, playable.first(), loopOnCompletion = true)
        }
    }

    fun openArtistFromHit(hit: ArtistHit) {
        openArtistReference(name = hit.name, browseId = hit.browseId, artworkHint = hit.thumbnailUrl)
    }

    private fun recordPlaybackHistory(track: Track) {
        if (track.title.isBlank() || track.artist.isBlank()) return
        val snapshot = _state.value
        val artworkDonors = buildList {
            addAll(snapshot.personalOrbitTracks)
            addAll(snapshot.recentSearches)
            addAll(snapshot.charts)
            addAll(snapshot.homeSections.flatMap { it.tracks })
            addAll(snapshot.favorites)
            addAll(snapshot.tracks)
        }
        val stableTrack = DerbisPersonalOrbit.prepareForOrbit(track, artworkDonors)
        val updated = (listOf(stableTrack) + snapshot.recentSearches)
            .distinctBy { DerbisPersonalOrbit.identityKey(it) }
            .take(DerbisPersonalOrbit.DISPLAY_LIMIT)
        val orbit = DerbisPersonalOrbit.build(
            currentTrack = stableTrack,
            recentSearches = updated,
            favorites = snapshot.favorites,
            tracks = snapshot.tracks,
            homeSections = snapshot.homeSections,
            charts = snapshot.charts,
            cachedOrbit = snapshot.personalOrbitTracks,
            limit = DerbisPersonalOrbit.DISPLAY_LIMIT,
            languageCode = snapshot.languageCode,
            discoveries = smartOrbitDiscoveries,
            excluded = smartOrbitExclusion()
        )
        _state.update { it.copy(recentSearches = updated, personalOrbitTracks = orbit) }
        val appContext = getApplication<Application>().applicationContext
        if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings) && DerbisPersonalOrbit.hasAnyArtwork(stableTrack)) {
            DerbisArtworkCache.preloadPriority(appContext, listOf(stableTrack), 1)
        }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.saveRecentSearches(updated)
            preferences.savePersonalOrbitTracks(orbit, snapshot.languageCode)
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings) && DerbisPersonalOrbit.hasAnyArtwork(stableTrack)) {
                DerbisArtworkCache.cachePersistent(appContext, listOf(stableTrack), 1)
            }
        }
        if (needsOfficialMetadata(stableTrack)) {
            refreshOfficialOrbitArtwork(stableTrack)
        }
    }

    private fun refreshOfficialOrbitArtwork(track: Track) {
        enqueueOfficialMetadata(listOf(track), 1, false)
    }

    private fun refreshOfficialMetadataBatch(
        tracks: List<Track>,
        limit: Int,
        deferUntilHomeIdle: Boolean = false
    ) {
        enqueueOfficialMetadata(tracks, limit, deferUntilHomeIdle)
    }

    private fun refreshMissingOfficialOrbitArtwork(tracks: List<Track>, deferUntilHomeIdle: Boolean = false) {
        orbitArtworkJob?.cancel()
        orbitArtworkJob = viewModelScope.launch {
            val startupPlan = homeStartupWorkPlan()
            delay(if (deferUntilHomeIdle) startupPlan.secondaryStartDelayMs else 250L)
            if (deferUntilHomeIdle) awaitHomeUiIdle(startupPlan)
            enqueueOfficialMetadata(tracks, DerbisPersonalOrbit.DISPLAY_LIMIT, false)
            _state.value.quickPickSeeds
                .chunked(OFFICIAL_METADATA_MAX_BATCH_SIZE)
                .forEach { seeds -> enqueueOfficialMetadata(seeds, OFFICIAL_METADATA_MAX_BATCH_SIZE, false) }
        }
    }

    private fun enqueueOfficialMetadata(
        tracks: List<Track>,
        limit: Int,
        deferUntilHomeIdle: Boolean
    ) {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        val pending = tracks
            .asSequence()
            .filter { it.title.isNotBlank() && it.artist.isNotBlank() }
            .filter(::needsOfficialMetadata)
            .distinctBy { DerbisPersonalOrbit.identityKey(it) }
            .take(limit.coerceIn(1, OFFICIAL_METADATA_MAX_BATCH_SIZE))
            .toList()
        if (pending.isEmpty()) return
        pending.forEach { track ->
            val key = DerbisPersonalOrbit.identityKey(track)
            if (key !in officialMetadataInFlightKeys) {
                officialMetadataPending.merge(key, track) { existing, incoming -> richerOfficialMetadataSeed(existing, incoming) }
            }
        }
        if (officialMetadataPending.isEmpty()) return
        if (deferUntilHomeIdle) officialMetadataDeferUntilIdle.set(true)
        officialMetadataSignal.trySend(Unit)
    }

    private fun richerOfficialMetadataSeed(existing: Track, incoming: Track): Track {
        return if (officialMetadataSeedScore(incoming) >= officialMetadataSeedScore(existing)) incoming else existing
    }

    private fun officialMetadataSeedScore(track: Track): Int {
        return listOf(
            track.album,
            track.thumbnailUrl,
            track.largeThumbnailUrl,
            track.isrc,
            track.upc,
            track.releaseDate,
            track.albumBrowseId,
            track.canonicalAlbumUrl
        ).count(String::isNotBlank) * 10 + track.metadataConfidence.coerceIn(0, 100)
    }

    private suspend fun consumeOfficialMetadataQueue() {
        for (ignored in officialMetadataSignal) {
            while (currentCoroutineContext().isActive) {
                if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
                    officialMetadataPending.clear()
                    break
                }
                if (officialMetadataDeferUntilIdle.getAndSet(false)) {
                    awaitHomeUiIdle(homeStartupWorkPlan())
                }
                val batch = officialMetadataPending.entries
                    .asSequence()
                    .mapNotNull { entry ->
                        if (officialMetadataInFlightKeys.add(entry.key)) entry.key to entry.value else null
                    }
                    .take(OFFICIAL_METADATA_MAX_BATCH_SIZE)
                    .toList()
                if (batch.isEmpty()) break
                batch.forEach { (key, track) -> officialMetadataPending.remove(key, track) }
                val enrichedTracks = Collections.synchronizedList(mutableListOf<Track>())
                val semaphore = Semaphore(OFFICIAL_METADATA_CONCURRENCY)
                coroutineScope {
                    batch.map { (key, track) ->
                        launch {
                            try {
                                semaphore.withPermit {
                                    if (!isActive || dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return@withPermit
                                    awaitHomeUiIdle()
                                    if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return@withPermit
                                    val enriched = resolveOfficialOrbitArtwork(track, _state.value.languageCode)
                                        ?: return@withPermit
                                    enrichedTracks += enriched
                                }
                            } finally {
                                officialMetadataInFlightKeys.remove(key)
                            }
                        }
                    }.forEach { it.join() }
                }
                if (enrichedTracks.isNotEmpty()) {
                    awaitHomeUiIdle()
                    applyOfficialOrbitArtworkBatch(enrichedTracks.toList())
                }
                if (officialMetadataPending.isEmpty()) break
            }
        }
    }

    private fun needsOfficialMetadata(track: Track): Boolean {
        if (com.yasuda.derbis.data.spotify.preservesPersonalMetadata(track)) return false
        return !DerbisPersonalOrbit.hasSquareAlbumArtwork(track) ||
            !track.metadataProvider.equals("spotify", ignoreCase = true) ||
            (track.canonicalAlbumUrl.isBlank() && track.releaseDate.isBlank())
    }

    private fun officialMetadataConfidence(score: Int): Int = when {
        score >= 500 -> 100
        score >= 420 -> 96
        score >= 360 -> 91
        score >= 320 -> 86
        score >= 280 -> 80
        score >= 240 -> 72
        score >= 200 -> 64
        else -> (score / 4).coerceIn(0, 63)
    }

    private suspend fun resolveOfficialOrbitArtwork(track: Track, languageCode: String): Track? {
        if (!needsOfficialMetadata(track)) return track
        val selectedCountry = ChartsCatalog.regions
            .firstOrNull { it.id == _state.value.selectedChartId }
            ?.country
            .orEmpty()
            .ifBlank { ChartsCatalog.defaultRegionForLanguage(languageCode).country }
        val official = try {
            officialArtworkRepository.find(track, selectedCountry)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        if (official != null) {
            val enrichedGenres = official.genres.map { it.lowercase(Locale.ROOT) }.toSet()
            val combinedMoodTags = (track.moodTags + enrichedGenres).filter { it.isNotBlank() }.toSet()
            return track.copy(
                album = official.album.ifBlank { track.album },
                thumbnailUrl = official.thumbnailUrl,
                largeThumbnailUrl = official.largeThumbnailUrl,
                isrc = official.isrc.ifBlank { track.isrc },
                upc = official.upc.ifBlank { track.upc },
                releaseDate = official.releaseDate.ifBlank { track.releaseDate },
                year = official.year.ifBlank { track.year },
                trackNumber = official.trackNumber.takeIf { it > 0 } ?: track.trackNumber,
                discNumber = official.discNumber.takeIf { it > 0 } ?: track.discNumber,
                trackTotal = official.trackTotal.takeIf { it > 0 } ?: track.trackTotal,
                discTotal = official.discTotal.takeIf { it > 0 } ?: track.discTotal,
                composer = official.composer.ifBlank { track.composer },
                albumArtist = official.albumArtist.ifBlank { track.albumArtist },
                copyright = official.copyright.ifBlank { track.copyright },
                appleSongId = official.appleSongId.ifBlank { track.appleSongId },
                appleAlbumId = official.appleAlbumId.ifBlank { track.appleAlbumId },
                explicit = official.explicit || track.explicit,
                metadataProvider = official.provider.ifBlank { track.metadataProvider },
                metadataConfidence = maxOf(track.metadataConfidence, officialMetadataConfidence(official.score)),
                canonicalAlbumUrl = official.canonicalAlbumUrl.ifBlank { track.canonicalAlbumUrl },
                moodTags = combinedMoodTags
            )
        }
        val musicMatches = runCatching {
            repository.search("${track.title} ${track.artist}", 10, languageCode)
        }.getOrDefault(emptyList())
        val officialTrack = DerbisPersonalOrbit.prepareForOrbit(track, musicMatches)
        return officialTrack.takeIf { DerbisPersonalOrbit.hasSquareAlbumArtwork(it) }
    }

    private fun isSpotifyArtworkUrl(url: String): Boolean = url.startsWith("https://i.scdn.co/image/")

    private suspend fun applyOfficialOrbitArtworkBatch(enrichedTracks: List<Track>) {
        val enrichedByKey = enrichedTracks
            .distinctBy { DerbisPersonalOrbit.identityKey(it) }
            .associateBy { DerbisPersonalOrbit.identityKey(it) }
        if (enrichedByKey.isEmpty()) return
        val orbitExclusion = smartOrbitExclusion()
        var persistedHistory: List<Track> = emptyList()
        var persistedOrbit: List<Track> = emptyList()
        var persistedHomeAlbums: List<AlbumHit> = emptyList()
        var persistedFavorites: List<Track> = emptyList()
        var persistedPlaylists: List<Playlist> = emptyList()
        var shouldPersistFavorites = false
        var shouldPersistPlaylists = false
        var languageCode = _state.value.languageCode
        var searchArtworkPatch: ((SearchResults) -> SearchResults)? = null
        _state.update { current ->
            fun withArtwork(item: Track): Track {
                if (com.yasuda.derbis.data.spotify.preservesPersonalMetadata(item)) return item
                val enriched = enrichedByKey[DerbisPersonalOrbit.identityKey(item)] ?: return item
                val keepsArtwork = DerbisPersonalOrbit.hasSquareAlbumArtwork(item) &&
                    (isSpotifyArtworkUrl(item.thumbnailUrl) || !isSpotifyArtworkUrl(enriched.thumbnailUrl))
                return item.copy(
                    album = if (keepsArtwork) item.album.ifBlank { enriched.album } else enriched.album.ifBlank { item.album },
                    thumbnailUrl = if (keepsArtwork) item.thumbnailUrl else enriched.thumbnailUrl.ifBlank { item.thumbnailUrl },
                    largeThumbnailUrl = if (keepsArtwork) item.largeThumbnailUrl else enriched.largeThumbnailUrl.ifBlank { item.largeThumbnailUrl },
                    isrc = enriched.isrc.ifBlank { item.isrc },
                    upc = enriched.upc.ifBlank { item.upc },
                    releaseDate = enriched.releaseDate.ifBlank { item.releaseDate },
                    year = enriched.year.ifBlank { item.year },
                    trackNumber = enriched.trackNumber.takeIf { it > 0 } ?: item.trackNumber,
                    discNumber = enriched.discNumber.takeIf { it > 0 } ?: item.discNumber,
                    trackTotal = enriched.trackTotal.takeIf { it > 0 } ?: item.trackTotal,
                    discTotal = enriched.discTotal.takeIf { it > 0 } ?: item.discTotal,
                    composer = enriched.composer.ifBlank { item.composer },
                    albumArtist = enriched.albumArtist.ifBlank { item.albumArtist },
                    copyright = enriched.copyright.ifBlank { item.copyright },
                    appleSongId = enriched.appleSongId.ifBlank { item.appleSongId },
                    appleAlbumId = enriched.appleAlbumId.ifBlank { item.appleAlbumId },
                    explicit = enriched.explicit || item.explicit,
                    metadataProvider = enriched.metadataProvider.ifBlank { item.metadataProvider },
                    metadataConfidence = maxOf(item.metadataConfidence, enriched.metadataConfidence),
                    canonicalAlbumUrl = enriched.canonicalAlbumUrl.ifBlank { item.canonicalAlbumUrl },
                    moodTags = (item.moodTags + enriched.moodTags).filter { it.isNotBlank() }.toSet()
                )
            }

            fun normalizedMetadataText(value: String): String =
                com.yasuda.derbis.nexus.identity.MusicIdentityText.normalize(value)

            fun withAlbumMetadata(item: AlbumHit): AlbumHit {
                val targetTitle = normalizedMetadataText(item.title)
                val targetArtist = normalizedMetadataText(item.artist)
                val enriched = enrichedByKey.values
                    .asSequence()
                    .mapNotNull { track ->
                        val candidateAlbum = normalizedMetadataText(track.album)
                        val candidateArtist = normalizedMetadataText(track.artist)
                        val albumScore = when {
                            targetTitle.isBlank() || candidateAlbum.isBlank() -> 0
                            targetTitle == candidateAlbum -> 4
                            targetTitle.contains(candidateAlbum) || candidateAlbum.contains(targetTitle) -> 2
                            else -> 0
                        }
                        val artistScore = when {
                            targetArtist.isBlank() || candidateArtist.isBlank() -> 0
                            targetArtist == candidateArtist -> 3
                            targetArtist.contains(candidateArtist) || candidateArtist.contains(targetArtist) -> 1
                            else -> 0
                        }
                        val sameArtistBrowseId = item.artistBrowseId.isNotBlank() &&
                            track.artistBrowseIds.any { it.equals(item.artistBrowseId, ignoreCase = true) }
                        val sameAlbumBrowseId = item.browseId.isNotBlank() &&
                            track.albumBrowseId.equals(item.browseId, ignoreCase = true)
                        val sameUpc = item.upc.isNotBlank() && track.upc.isNotBlank() &&
                            item.upc.equals(track.upc, ignoreCase = true)
                        val strongIdentifier = sameAlbumBrowseId || sameUpc
                        val artistCompatible = artistScore > 0 || sameArtistBrowseId
                        if (!com.yasuda.derbis.data.spotify.sameSpotifyAlbum(item.title, track.album)) {
                            return@mapNotNull null
                        }
                        if (!artistCompatible) return@mapNotNull null
                        val score = albumScore + artistScore + if (strongIdentifier) 4 else 0
                        (track to score).takeIf { score >= 5 }
                    }
                    .maxWithOrNull(compareBy<Pair<Track, Int>> { it.second }.thenBy { it.first.metadataConfidence })
                    ?.first
                    ?: return item
                return item.copy(
                    title = enriched.album.ifBlank { item.title },
                    year = enriched.year.ifBlank { item.year },
                    thumbnailUrl = enriched.largeThumbnailUrl.ifBlank {
                        enriched.thumbnailUrl.ifBlank { item.thumbnailUrl }
                    },
                    explicit = enriched.explicit || item.explicit,
                    releaseDate = enriched.releaseDate.ifBlank { item.releaseDate },
                    upc = enriched.upc.ifBlank { item.upc },
                    canonicalUrl = enriched.canonicalAlbumUrl.ifBlank { item.canonicalUrl },
                    metadataProvider = enriched.metadataProvider.ifBlank { item.metadataProvider },
                    metadataConfidence = maxOf(item.metadataConfidence, enriched.metadataConfidence)
                )
            }

            val currentTrack = current.currentTrack?.let(::withArtwork)
            val recentSearches = current.recentSearches.map(::withArtwork)
            val cachedOrbit = current.personalOrbitTracks.map(::withArtwork)
            val tracks = current.tracks.map(::withArtwork)
            val queue = current.queue.map(::withArtwork)
            val searchResults = current.searchResults.map(::withArtwork)
            val favorites = current.favorites.map(::withArtwork)
            val charts = current.charts.map(::withArtwork)
            val quickPickSeeds = current.quickPickSeeds.map(::withArtwork)
            val homeAlbums = current.homeAlbums
                .map(::withAlbumMetadata)
                .distinctBy(::albumRecommendationDeduplicationKey)
            val homeSections = current.homeSections.map { section ->
                section.copy(tracks = section.tracks.map(::withArtwork))
            }
            val exploreTracks = current.exploreTracks.map(::withArtwork)
            val exploreFreshTracks = current.exploreFreshTracks.map(::withArtwork)
            val exploreWorldFreshTracks = current.exploreWorldFreshTracks.map(::withArtwork)
            val exploreVideos = current.exploreVideos.map(::withArtwork)
            val exploreSamples = current.exploreSamples.map(::withArtwork)
            val recentListens = current.recentListens.map(::withArtwork)
            val playlists = current.playlists.map { playlist ->
                playlist.copy(tracks = playlist.tracks.map(::withArtwork))
            }
            val openPlaylist = current.openPlaylist?.let { playlist ->
                playlist.copy(tracks = playlist.tracks.map(::withArtwork))
            }
            val patchSearchArtwork: (SearchResults) -> SearchResults = { results ->
                results.copy(
                    topTrack = results.topTrack?.let(::withArtwork),
                    songs = results.songs.map(::withArtwork),
                    albums = results.albums
                        .map(::withAlbumMetadata)
                        .distinctBy(::searchAlbumDeduplicationKey)
                )
            }
            searchArtworkPatch = patchSearchArtwork
            val searchData = patchSearchArtwork(current.searchData)
            val albumDetail = current.albumDetail?.let { detail ->
                detail.copy(
                    album = withAlbumMetadata(detail.album),
                    tracks = detail.tracks.map(::withArtwork),
                    otherVersions = detail.otherVersions.map(::withAlbumMetadata)
                )
            }
            val artistProfile = current.artistProfile?.let { profile ->
                profile.copy(
                    topSongs = profile.topSongs.map(::withArtwork),
                    videos = profile.videos.map(::withArtwork)
                )
            }
            val orbit = DerbisPersonalOrbit.build(
                currentTrack = currentTrack,
                recentSearches = recentSearches,
                favorites = favorites,
                tracks = tracks,
                homeSections = homeSections,
                charts = charts,
                cachedOrbit = cachedOrbit,
                limit = DerbisPersonalOrbit.DISPLAY_LIMIT,
                languageCode = current.languageCode,
                discoveries = smartOrbitDiscoveries,
                excluded = orbitExclusion
            )
            persistedHistory = recentSearches
            persistedOrbit = orbit
            persistedHomeAlbums = homeAlbums
            persistedFavorites = favorites
            persistedPlaylists = (playlists + listOfNotNull(openPlaylist)).distinctBy { it.id }
            shouldPersistFavorites = current.favorites.any {
                DerbisPersonalOrbit.identityKey(it) in enrichedByKey.keys
            }
            shouldPersistPlaylists = persistedPlaylists.any { playlist ->
                playlist.tracks.any { DerbisPersonalOrbit.identityKey(it) in enrichedByKey.keys }
            }
            languageCode = current.languageCode
            current.copy(
                currentTrack = currentTrack,
                recentSearches = recentSearches,
                personalOrbitTracks = orbit,
                tracks = tracks,
                queue = queue,
                searchResults = searchResults,
                favorites = favorites,
                charts = charts,
                quickPickSeeds = quickPickSeeds,
                homeAlbums = homeAlbums,
                homeSections = homeSections,
                exploreTracks = exploreTracks,
                exploreFreshTracks = exploreFreshTracks,
                exploreWorldFreshTracks = exploreWorldFreshTracks,
                exploreVideos = exploreVideos,
                exploreSamples = exploreSamples,
                recentListens = recentListens,
                playlists = playlists,
                openPlaylist = openPlaylist,
                searchData = searchData,
                albumDetail = albumDetail,
                artistProfile = artistProfile
            )
        }
        val exploreSnapshot = _state.value
        val exploreCacheKey = when {
            exploreSnapshot.exploreCategoryParams != null ->
                "provider:${exploreSnapshot.languageCode}:${exploreSnapshot.exploreCategoryParams}"
            exploreSnapshot.exploreZoneId != null ->
                "zone:${exploreSnapshot.languageCode}:${exploreSnapshot.exploreZoneId}"
            else -> null
        }
        if (exploreCacheKey != null && exploreSnapshot.exploreTracks.isNotEmpty()) {
            exploreCache[exploreCacheKey] = exploreSnapshot.exploreTracks
        }
        searchArtworkPatch?.let(searchEngine::patchResults)
        persistHomeSnapshot()
        enrichedByKey.values.forEach { queueEngine.updateTrackMetadata(it) }
        val appContext = getApplication<Application>().applicationContext
        val artworkTracks = persistedOrbit
            .filter { DerbisPersonalOrbit.identityKey(it) in enrichedByKey.keys }
            .take(DerbisPersonalOrbit.DISPLAY_LIMIT)
        withContext(Dispatchers.IO) {
            preferences.saveRecentSearches(persistedHistory)
            preferences.savePersonalOrbitTracks(persistedOrbit, languageCode)
            preferences.saveHomeAlbums(persistedHomeAlbums, languageCode)
            if (shouldPersistFavorites) favoritesStore.saveSuspending(persistedFavorites)
            if (shouldPersistPlaylists) playlistStore.updateTrackMetadata(persistedPlaylists)
            if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings) && artworkTracks.isNotEmpty()) {
                DerbisArtworkCache.cachePersistent(appContext, artworkTracks, artworkTracks.size)
            }
        }
        if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings) && artworkTracks.isNotEmpty()) {
            DerbisArtworkCache.preloadPriority(
                appContext,
                artworkTracks,
                artworkTracks.size
            )
        }
    }

    fun playQueueTrack(track: Track) {
        leaveLiveRadioQueue()
        val snapshot = queueEngine.state.value
        val index = snapshot.tracks.indexOfFirst { samePlayableTrack(it, track) }
        if (index < 0) {
            play(track)
            return
        }
        if (routeJamAction(JamAction.SelectIndex(index))) return
        queueEngine.select(index, positionMs = explicitTrackStartPositionMs(), rememberCurrent = true)
        restartExplicitTrackAtBeginning()
        loopCurrentQueueOnCompletion = snapshot.tracks.size > 1
        startResolve(snapshot.tracks[index])
    }

    fun playLiveRadio(station: RadioStation) {
        selectLiveRadioStation(station, playWhenReady = true)
        if (_state.value.liveRadioStation?.uuid != station.uuid) return
        viewModelScope.launch {
            runCatchingPreservingCancellation { liveRadioRepository.recordRecent(station) }
            if (!station.isCustom) runCatchingPreservingCancellation { liveRadioRepository.recordClick(station.uuid) }
        }
    }

    private fun selectLiveRadioStation(station: RadioStation, playWhenReady: Boolean) {
        if (jamController.rejectGuestLocalMutation()) return
        if (playWhenReady && !hasInternetCapableNetwork()) {
            _state.update {
                it.copy(playerError = DerbisLiveRadioCatalog.forCode(it.languageCode).internetRequired)
            }
            return
        }
        val streamUrl = station.preferredStreamUrl
        if (streamUrl.isBlank()) {
            _state.update {
                it.copy(playerError = DerbisLiveRadioCatalog.streamUnavailable(it.languageCode))
            }
            return
        }
        val track = station.toTrack(streamUrl)
        if (playWhenReady) {
            pendingResumeJob?.cancel()
            pendingResumeJob = null
        }
        playbackGeneration.begin(playbackIdentity(track))
        streamTransitionId++
        playJob?.cancel()
        cancelResolutionSideJobs()
        cancelBackgroundWarmups(cancelList = true)
        flushListenSession()
        sponsorJob?.cancel()
        sponsorSegments = emptyList()
        sponsorSkipTracker.reset()
        loopCurrentQueueOnCompletion = false
        streamRecoveryJob?.cancel()
        liveRadioRecoveryAttempt = 0
        liveRadioSessionRecoveries = 0
        liveRadioTriedStreams = setOf(station.preferredStreamUrl, station.alternateStreamUrl)
        liveRadioSiblingStreams = null
        liveRadioArtwork = ""
        if (liveRadioQueueSnapshot == null) {
            liveRadioQueueSnapshot = queueEngine.state.value
            liveRadioPlayNextPendingIdentities = emptyList()
            queueEngine.beginTransientPlayback(liveRadioQueueSnapshot!!, listOf(track), 0)
        } else {
            queueEngine.replaceTransient(listOf(track), 0)
        }
        queueIndex = 0
        pendingSeekMs = 0L
        if (playWhenReady) player.play(track, videoMode = false, startPositionMs = 0L)
        _state.update {
            it.copy(
                currentTrack = track,
                liveRadioStation = station,
                liveRadioNowPlaying = "",
                liveRadioReconnectAttempt = 0,
                isVideoMode = false,
                pendingVideoMode = null,
                isPlaying = playWhenReady,
                isResolving = false,
                positionMs = 0L,
                bufferedPositionMs = 0L,
                durationMs = 0L,
                playerError = null,
                motionArtwork = null,
                motionArtworkLoading = false,
                showQueue = false,
                showLyrics = false,
                lyrics = emptyList(),
                lyricsSections = emptyList(),
                lyricsLoading = false,
                lyricsSynced = false,
                lyricsProvider = "",
                lyricsTranslationState = LyricsTranslationState.DISABLED,
                activeLyric = null,
                youtubeEngagement = YoutubeEngagementState()
            )
        }
        updateWidget()
        saveLiveRadioPlayback(station)
        refreshLiveRadioArtwork(station, track.id)
    }

    private fun saveLiveRadioPlayback(station: RadioStation?) {
        liveRadioPlaybackSaveJob?.cancel()
        liveRadioPlaybackSaveJob = viewModelScope.launch {
            liveRadioRepository.savePlaybackStation(station)
        }
    }

    private fun refreshLiveRadioArtwork(station: RadioStation, trackId: String) {
        liveRadioArtworkJob?.cancel()
        liveRadioArtworkJob = viewModelScope.launch {
            val artwork = LiveRadioArtworkResolver.playerArtwork(getApplication(), station) ?: return@launch
            if (_state.value.liveRadioStation?.uuid != station.uuid) return@launch
            liveRadioArtwork = artwork
            var published = false
            _state.update { current ->
                val activeTrack = current.currentTrack?.takeIf {
                    it.id == trackId && current.liveRadioStation?.uuid == station.uuid
                }
                if (activeTrack == null) {
                    current
                } else {
                    published = true
                    current.copy(currentTrack = activeTrack.copy(thumbnailUrl = artwork, largeThumbnailUrl = artwork))
                }
            }
            if (!published) return@launch
            PlaybackService.publishLiveRadioArtwork(trackId, artwork)
            updateWidget()
        }
    }

    private fun recoverLiveRadioStream(failedTrack: Track, playWhenReady: Boolean, errorMessage: String) {
        if (PlaybackService.isExplicitPauseActive) {
            _state.update { it.copy(isPlaying = false, isResolving = false, liveRadioReconnectAttempt = 0) }
            return
        }
        val station = _state.value.liveRadioStation ?: return
        if (failedTrack.id != station.toTrack().id) return
        val attempt = liveRadioRecoveryAttempt + 1
        liveRadioSessionRecoveries++
        val playingSibling = failedTrack.streamUrl !in setOf(station.preferredStreamUrl, station.alternateStreamUrl)
        val recovery = liveRadioRetryPlan(station, failedTrack.streamUrl, attempt)
            ?.takeIf { liveRadioSessionRecoveries <= LIVE_RADIO_MAX_SESSION_RECOVERIES }
            ?.let { plan -> if (playingSibling) plan.copy(streamUrl = failedTrack.streamUrl) else plan }
        if (recovery == null) {
            tryLiveRadioSiblingStream(station, playWhenReady, errorMessage)
            return
        }
        liveRadioRecoveryAttempt = attempt
        _state.update {
            it.copy(
                isPlaying = false,
                isResolving = true,
                liveRadioReconnectAttempt = attempt,
                playerError = null
            )
        }
        streamRecoveryJob?.cancel()
        streamRecoveryJob = viewModelScope.launch {
            delay(recovery.delayMs)
            if (!isActive || _state.value.liveRadioStation?.uuid != station.uuid) return@launch
            if (!player.hasMediaItem || !player.playWhenReady) {
                stopLiveRadioRecovery()
                return@launch
            }
            val replacement = station.toTrack(recovery.streamUrl, liveRadioArtwork)
            val shouldResume = playWhenReady && !PlaybackService.isExplicitPauseActive
            queueEngine.replaceTransient(listOf(replacement), 0)
            player.replaceSource(
                track = replacement,
                positionMs = 0L,
                videoMode = false,
                playWhenReady = shouldResume
            )
            _state.update {
                it.copy(
                    currentTrack = replacement,
                    isPlaying = shouldResume,
                    isResolving = false,
                    liveRadioReconnectAttempt = attempt,
                    playerError = null
                )
            }
            updateWidget()
            delay(LIVE_RADIO_RECOVERY_STABLE_MS)
            if (_state.value.liveRadioStation?.uuid == station.uuid && player.isRendering) {
                liveRadioRecoveryAttempt = 0
                player.markRecoverySucceeded()
                _state.update { it.copy(liveRadioReconnectAttempt = 0) }
            }
        }
    }

    private fun tryLiveRadioSiblingStream(station: RadioStation, playWhenReady: Boolean, errorMessage: String) {
        streamRecoveryJob?.cancel()
        if (PlaybackService.isExplicitPauseActive) {
            _state.update { it.copy(isPlaying = false, isResolving = false, liveRadioReconnectAttempt = 0) }
            return
        }
        if (!playWhenReady || liveRadioSessionRecoveries > LIVE_RADIO_MAX_SESSION_RECOVERIES) {
            failLiveRadioStation(errorMessage)
            return
        }
        _state.update {
            it.copy(
                isPlaying = false,
                isResolving = true,
                liveRadioReconnectAttempt = LIVE_RADIO_RETRY_DELAYS_MS.size + 1,
                playerError = null
            )
        }
        streamRecoveryJob = viewModelScope.launch {
            val siblings = liveRadioSiblingStreams ?: withTimeoutOrNull(LIVE_RADIO_SIBLING_LOOKUP_TIMEOUT_MS) {
                try {
                    liveRadioRepository.siblingStreams(station)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    emptyList()
                }
            }.orEmpty().also { liveRadioSiblingStreams = it }
            if (_state.value.liveRadioStation?.uuid != station.uuid) return@launch
            if (PlaybackService.isExplicitPauseActive) {
                _state.update { it.copy(isPlaying = false, isResolving = false, liveRadioReconnectAttempt = 0) }
                return@launch
            }
            val next = siblings.firstOrNull { it !in liveRadioTriedStreams }
            if (next == null || !hasInternetCapableNetwork()) {
                failLiveRadioStation(errorMessage)
                return@launch
            }
            liveRadioTriedStreams = liveRadioTriedStreams + next
            liveRadioRecoveryAttempt = 0
            val replacement = station.toTrack(next, liveRadioArtwork)
            queueEngine.replaceTransient(listOf(replacement), 0)
            player.play(replacement, videoMode = false, startPositionMs = 0L)
            _state.update {
                it.copy(
                    currentTrack = replacement,
                    isPlaying = true,
                    isResolving = false,
                    playerError = null
                )
            }
            updateWidget()
            delay(LIVE_RADIO_RECOVERY_STABLE_MS)
            if (_state.value.liveRadioStation?.uuid == station.uuid && player.isRendering) {
                player.markRecoverySucceeded()
                _state.update { it.copy(liveRadioReconnectAttempt = 0) }
            }
        }
    }

    private fun failLiveRadioStation(errorMessage: String) {
        if (BuildConfig.DEBUG) Timber.w("live radio unavailable after recovery: %s", errorMessage)
        liveRadioRecoveryAttempt = 0
        player.stop()
        _state.update {
            it.copy(
                isPlaying = false,
                isResolving = false,
                liveRadioReconnectAttempt = 0,
                playerError = liveRadioUnavailableMessage()
            )
        }
        updateWidget()
    }

    private fun stopLiveRadioRecovery() {
        liveRadioRecoveryAttempt = 0
        player.stop()
        _state.update {
            it.copy(
                isPlaying = false,
                isResolving = false,
                liveRadioReconnectAttempt = 0
            )
        }
        updateWidget()
    }

    private fun liveRadioUnavailableMessage(): String {
        val languageCode = _state.value.languageCode
        return if (hasInternetCapableNetwork()) {
            DerbisLiveRadioCatalog.streamUnavailable(languageCode)
        } else {
            DerbisLiveRadioCatalog.forCode(languageCode).internetRequired
        }
    }

    private fun leaveLiveRadioQueue() {
        val preserved = liveRadioQueueSnapshot ?: return
        saveLiveRadioPlayback(null)
        liveRadioQueueSnapshot = null
        liveRadioPlayNextPendingIdentities = emptyList()
        liveRadioRecoveryAttempt = 0
        liveRadioSessionRecoveries = 0
        liveRadioTriedStreams = emptySet()
        liveRadioSiblingStreams = null
        streamRecoveryJob?.cancel()
        liveRadioArtworkJob?.cancel()
        liveRadioArtwork = ""
        queueEngine.endTransientPlayback(preserved)
        _state.update {
            it.copy(
                liveRadioStation = null,
                liveRadioNowPlaying = "",
                liveRadioReconnectAttempt = 0
            )
        }
    }

    fun play(track: Track) {
        if (_state.value.jam.role == JamRole.Guest) {
            val index = _state.value.jam.session?.queue?.indexOfFirst { it.id == track.id } ?: -1
            routeJamAction(if (index >= 0) JamAction.SelectIndex(index) else JamAction.AddTrack(toJamTrack(track)))
            return
        }
        leaveLiveRadioQueue()
        _state.update { current -> current.withExplicitPlaybackMode(videoMode = false) }
        // A single-song action starts a listening session, not an implicit finite queue assembled
        // from nearby Home/search results. Explicit albums and playlists use playFrom instead.
        loopCurrentQueueOnCompletion = false
        val endlessEnabled = preferences.isEndlessListeningEnabled()
        queueEngine.replace(listOf(track), 0, keepPlaybackModes = true, radioEnabled = endlessEnabled)
        restartExplicitTrackAtBeginning()
        radioJob?.cancel()
        if (endlessEnabled) {
            beginRadioSession()
            // Seed the first Endless Listening page now, rather than waiting for playback prefetch.
            // This keeps the queue populated while the selected song starts resolving.
            ensureRadioTail(force = true)
        } else {
            radioSession.set(null)
        }
        queueIndex = 0
        startResolve(track)
    }

    fun playFrom(
        list: List<Track>,
        track: Track,
        loopOnCompletion: Boolean = false,
        mixStudioPlaylistId: String? = null
    ) {
        if (list.isEmpty()) return
        if (_state.value.jam.role == JamRole.Guest) {
            play(track)
            return
        }
        if (mixStudioPlaylistId != null) mixStudioStore.activateForQueue(mixStudioPlaylistId, list)
        else mixStudioStore.clearActiveQueue()
        _state.update { current -> current.withExplicitPlaybackMode(videoMode = false) }
        leaveLiveRadioQueue()
        loopCurrentQueueOnCompletion = loopOnCompletion
        val index = list.indexOfFirst { samePlayableTrack(it, track) }.coerceAtLeast(0)
        val endlessEnabled = preferences.isEndlessListeningEnabled()
        queueEngine.replace(list, index, keepPlaybackModes = true, radioEnabled = endlessEnabled)
        restartExplicitTrackAtBeginning()
        radioJob?.cancel()
        if (endlessEnabled) {
            beginRadioSession()
            if (list.size <= 1) {
                // Single-track playback is an Endless Listening seed: fetch its first page immediately.
                ensureRadioTail(force = true)
            }
        } else {
            radioSession.set(null)
        }
        queueIndex = index
        startResolve(list.getOrElse(index) { track })
    }

    fun playAudioFrom(list: List<Track>, track: Track, loopOnCompletion: Boolean = false) {
        if (list.isEmpty()) return
        _state.update { current -> current.withExplicitPlaybackMode(videoMode = false) }
        playFrom(list, track, loopOnCompletion)
    }

    internal fun discoveryProfile(): com.yasuda.derbis.feature.discovery.DiscoveryTasteProfile {
        val snapshot = _state.value
        val market = com.yasuda.derbis.domain.DerbisContentLocales.forLanguage(snapshot.languageCode).chartCountry
        return com.yasuda.derbis.feature.discovery.DiscoveryTasteProfile.from(
            languageCode = snapshot.languageCode,
            market = market,
            recentListens = snapshot.recentListens,
            favorites = snapshot.favorites,
            playlistTracks = snapshot.playlists.asSequence().flatMap { it.tracks.asSequence() }.take(DISCOVERY_PLAYLIST_SIGNAL_LIMIT).toList(),
            followedArtists = snapshot.followedArtists.map { it.name },
            excludedArtists = snapshot.excludedArtists.map { it.name },
            similarArtists = snapshot.similarArtists.map { it.name }
        )
    }

    internal fun discoverySources(): com.yasuda.derbis.feature.discovery.DiscoverySources =
        com.yasuda.derbis.feature.discovery.DiscoverySources(
            similarToTrack = { seed -> repository.radio(seed, _state.value.languageCode, limit = DISCOVERY_SOURCE_LIMIT, diversify = true) },
            newMusic = { market, language -> discoveryNewMusic(market, language) },
            followedReleases = { discoveryFollowedReleases() },
            similarArtistTracks = { artist -> discoveryArtistTracks(artist) },
            regional = { market -> chartsRepository.topSongs(market, DISCOVERY_REGIONAL_LIMIT) },
            editorial = { language ->
                com.yasuda.derbis.domain.DerbisContentLocales.forLanguage(language).homeQueries.take(2)
                    .flatMap { query -> repository.search(query, DISCOVERY_SOURCE_LIMIT, language) }
            }
        )

    private suspend fun discoveryNewMusic(market: String, language: String): List<Track> = coroutineScope {
        val apple = async {
            runCatchingPreservingCancellation {
                com.yasuda.derbis.data.apple.AppleMusicEditorialRepository.get(getApplication<Application>())
                    .newMusic(market, language)?.page?.shelves.orEmpty()
                    .filter { it.kind == com.yasuda.derbis.data.apple.AppleCatalogShelfKind.Songs }
                    .flatMap { shelf -> shelf.items.mapNotNull(com.yasuda.derbis.data.apple.AppleCatalogTracks::fromItem) }
            }.getOrDefault(emptyList())
        }
        val fresh = async {
            runCatchingPreservingCancellation { chartsRepository.freshCurrentTracks(country = market, limit = DISCOVERY_SOURCE_LIMIT) }
                .getOrDefault(emptyList())
        }
        val tracks = fresh.await() + apple.await()
        if (tracks.isEmpty()) throw IllegalStateException("No new music available")
        tracks
    }

    private suspend fun discoveryFollowedReleases(): List<Track> {
        val snapshot = _state.value
        val entries = snapshot.releaseRadar.sortedByDescending { it.isFresh }.take(DISCOVERY_RELEASE_RADAR_LIMIT)
        if (entries.isEmpty()) return emptyList()
        return coroutineScope {
            entries.map { entry ->
                async {
                    val artistKey = com.yasuda.derbis.feature.discovery.discoveryPrimaryArtistKey(entry.artistName)
                    runCatchingPreservingCancellation {
                        repository.search(releaseRadarSearchQuery(entry), 4, snapshot.languageCode)
                            .firstOrNull { candidate ->
                                artistKey.isNotBlank() && com.yasuda.derbis.feature.discovery.discoveryArtistKeys(candidate.artist).contains(artistKey)
                            }
                    }.getOrNull()
                }
            }.mapNotNull { it.await() }
        }
    }

    private suspend fun discoveryArtistTracks(artist: String): List<Track> {
        val artistKey = com.yasuda.derbis.feature.discovery.discoveryPrimaryArtistKey(artist)
        if (artistKey.isBlank()) return emptyList()
        return repository.search(artist, DISCOVERY_ARTIST_LIMIT, _state.value.languageCode)
            .filter { com.yasuda.derbis.feature.discovery.discoveryArtistKeys(it.artist).contains(artistKey) }
    }

    internal suspend fun resolveDiscoveryAudio(track: Track): Track? = withTimeoutOrNull(DISCOVERY_RESOLVE_TIMEOUT_MS) {
        try {
            val matched = youtubePlayableTrack(track) ?: matchDiscoveryCandidate(track) ?: return@withTimeoutOrNull null
            val resolved = providerRouter.resolve(matched.copy(streamUrl = ""), false)
            if (resolved.id != matched.id || resolved.streamUrl.isBlank()) null
            else preserveEditorialArtwork(track, resolved)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            Timber.d(error, "Discovery preview resolution failed")
            null
        }
    }

    private suspend fun matchDiscoveryCandidate(track: Track): Track? {
        val query = "${track.title} ${track.artist}".trim()
        if (query.length < 2) return null
        return repository.search(query, DISCOVERY_MATCH_SEARCH_LIMIT, _state.value.languageCode)
            .asSequence()
            .filter { isPlaybackCandidateCompatible(track, it) && youtubePlayableTrack(it) != null }
            .filter { candidate ->
                track.durationMs <= 0L || candidate.durationMs <= 0L ||
                    kotlin.math.abs(candidate.durationMs - track.durationMs) <= DISCOVERY_MATCH_DURATION_TOLERANCE_MS
            }
            .map { it to playbackCandidateScore(track, it) }
            .filter { it.second >= DISCOVERY_MATCH_MIN_SCORE }
            .maxByOrNull { it.second }
            ?.first
            ?.let { DerbisPersonalOrbit.preferAlbumArtwork(youtubePlayableTrack(it) ?: it, track) }
    }

    internal fun pauseMainPlaybackForDiscovery(): String? {
        val snapshot = _state.value
        val current = snapshot.currentTrack ?: return null
        if (!snapshot.isPlaying && pendingResumeJob?.isActive != true) return null
        pause()
        return playbackIdentity(current)
    }

    internal fun resumeMainPlaybackAfterDiscovery(token: String) {
        val snapshot = _state.value
        val current = snapshot.currentTrack ?: return
        if (snapshot.isPlaying || snapshot.isResolving || playbackIdentity(current) != token) return
        togglePlay()
    }

    internal suspend fun saveDiscoveryTrack(playlistId: String, playlistName: String, track: Track): Boolean {
        val added = playlistStore.appendToStablePlaylist(playlistId, playlistName, track.copy(streamUrl = ""))
        loadPlaylists()
        return added
    }

    internal suspend fun removeDiscoveryTrack(playlistId: String, trackId: String) {
        playlistStore.removeTrack(playlistId, trackId)
        loadPlaylists()
        refreshOpenPlaylist(playlistId)
    }

    /** Legacy video-entry routes now start the same music as audio-only playback. */
    fun playVideoFrom(list: List<Track>, track: Track, loopOnCompletion: Boolean = false) =
        playAudioFrom(list, track, loopOnCompletion)

    fun beginSamplesPlayback() {
        _state.update { current ->
            if (current.isSamplesOpen) current else current.copy(isSamplesOpen = true)
        }
    }

    fun playSample(list: List<Track>, track: Track) {
        val selected = selectYoutubeShortSample(list, track) ?: return
        leaveLiveRadioQueue()
        val currentState = _state.value
        val actualPositionMs = player.positionMs.coerceAtLeast(0L).takeIf { it > 0L }
            ?: currentState.positionMs
        val startingTransientSession = samplesPlaybackSession == null
        if (startingTransientSession) {
            samplesPlaybackSession = SamplesPlaybackSession(
                queue = queueEngine.state.value.copy(positionMs = actualPositionMs),
                currentTrack = currentState.currentTrack,
                videoMode = currentState.isVideoMode,
                loopOnCompletion = loopCurrentQueueOnCompletion,
                wasPlaying = currentState.isPlaying,
                positionMs = actualPositionMs
            )
        }

        beginSamplesPlayback()
        val alreadyActive = currentState.currentTrack?.let { current -> sameYoutubeShortSample(current, selected) } == true &&
            currentState.isVideoMode && currentState.playerError == null

        loopCurrentQueueOnCompletion = false
        val session = samplesPlaybackSession ?: return
        if (startingTransientSession) {
            queueEngine.beginTransientPlayback(session.queue, listOf(selected), 0)
        } else {
            queueEngine.replaceTransient(listOf(selected), 0)
        }
        queueIndex = 0
        _state.update { current ->
            current.copy(isVideoMode = true, isSamplesOpen = true)
        }

        if (alreadyActive) {
            if (!currentState.isPlaying) togglePlay()
            return
        }
        pendingSeekMs = 0L
        startResolve(selected)
    }

    fun endSamplesPlayback() {
        val session = samplesPlaybackSession
        _state.update { current ->
            if (current.isSamplesOpen) current.copy(isSamplesOpen = false) else current
        }
        if (session == null) return
        samplesPlaybackSession = null
        playbackGeneration.begin("")
        streamTransitionId++
        playJob?.cancel()
        cancelResolutionSideJobs()
        cancelBackgroundWarmups(cancelList = true)
        loopCurrentQueueOnCompletion = session.loopOnCompletion

        val restoredQueue = queueEngine.endTransientPlayback(session.queue)
        queueIndex = restoredQueue.currentIndex
        val restoredTrack = session.currentTrack
        if (restoredTrack == null) {
            player.stop()
            _state.update {
                it.copy(
                    isVideoMode = session.videoMode,
                    currentTrack = null,
                    isPlaying = false,
                    isResolving = false,
                    positionMs = 0L,
                    bufferedPositionMs = 0L,
                    durationMs = 0L,
                    playerError = null
                )
            }
            updateWidget()
            return
        }

        val durationMs = restoredTrack.durationMs
        val resumeMs = session.positionMs.coerceAtLeast(0L).let { position ->
            if (durationMs > 0L) position.coerceAtMost(durationMs) else position
        }
        _state.update { it.copy(isVideoMode = session.videoMode, playerError = null) }

        if (restoredTrack.streamUrl.isBlank()) {
            pendingSeekMs = resumeMs
            startResolve(restoredTrack, startPaused = !session.wasPlaying)
            return
        }

        repository.replace(restoredTrack)
        player.play(restoredTrack, session.videoMode, startPositionMs = resumeMs)
        if (!session.wasPlaying) player.pause()
        queueEngine.updatePosition(resumeMs)
        _state.update {
            it.copy(
                currentTrack = restoredTrack,
                isVideoMode = session.videoMode,
                isPlaying = session.wasPlaying,
                isResolving = false,
                positionMs = resumeMs,
                bufferedPositionMs = resumeMs,
                durationMs = effectiveDuration(restoredTrack),
                motionArtwork = if (session.videoMode) null else it.motionArtwork,
                motionArtworkLoading = if (session.videoMode) false else it.motionArtworkLoading,
                playerError = null
            )
        }
        if (session.videoMode) {
            motionArtworkJob?.cancel()
            motionArtworkPrefetchJob?.cancel()
            motionArtworkRequestKey = null
        } else {
            refreshMotionArtworkAround(restoredTrack)
        }
        refreshQueuePrefetch()
        updateWidget()
    }

    private fun startResolve(track: Track, autoRetryWhenOffline: Boolean = false, startPaused: Boolean = false) {
        // A fresh library/search selection is an explicit play request even though resolving the
        // stream happens asynchronously. Auto-retries deliberately do not clear a user pause.
        if (!startPaused && !autoRetryWhenOffline) PlaybackService.beginExplicitPlaybackRequest()
        if (_state.value.interfaceSettings.blockAiContent && AiContentFilter.blocks(track)) {
            _state.update { current -> current.copy(playerError = "AI-generated content is blocked by AI Slop.") }
            return
        }
        pendingResumeJob?.cancel()
        pendingResumeJob = null
        streamTransitionId++
        cancelResolutionSideJobs(preserveMotionPrefetchKey = MotionArtworkIdentityKey.create(track))
        val engagementVideoId = youtubeEngagementVideoId(track)
        val requestId = playbackGeneration.begin(playbackIdentity(track)).generation
        val request = PlaybackResolveRequest(requestId, startPaused)
        playJob?.cancel()
        cancelBackgroundWarmups(cancelList = true)
        resolver.warmNetwork()
        _state.update {
            it.copy(
                isResolving = true,
                playerError = null,
                currentTrack = track.copy(streamUrl = ""),
                youtubeEngagement = YoutubeEngagementState(videoId = engagementVideoId),
                isPlaying = false,
                isAudioRendering = false,
                positionMs = 0L,
                bufferedPositionMs = 0L,
                durationMs = track.durationMs,
                motionArtwork = null,
                motionArtworkLoading = it.animationsEnabled && !it.isVideoMode
            )
        }
        fetchLyrics(track)
        prefetchLyricsAround(track)
        refreshMotionArtworkAround(track)
        playJob = viewModelScope.launch {
            resolveAndStartPlayback(track, request, autoRetryWhenOffline)
        }
    }

    private fun cancelResolutionSideJobs(preserveMotionPrefetchKey: String? = null) {
        modeSwitchJob?.cancel()
        if (_state.value.pendingVideoMode != null) {
            _state.update { it.copy(pendingVideoMode = null) }
        }
        streamRecoveryJob?.cancel()
        alternateModePrefetchJob?.cancel()
        youtubeEngagementJob?.cancel()
        motionArtworkJob?.cancel()
        motionArtworkRequestKey = null
        if (preserveMotionPrefetchKey == null || motionArtworkPrefetchKey != preserveMotionPrefetchKey) {
            motionArtworkPrefetchJob?.cancel()
        }
        youtubeDislikeJob?.cancel()
        youtubeCommentsJob?.cancel()
        youtubeCommentsPageJob?.cancel()
        youtubeCommentReplyJobs.values.forEach { it.cancel() }
        youtubeCommentReplyJobs.clear()
        youtubeCommentContinuationHistory.clear()
        youtubeEngagementGeneration.incrementAndGet()
    }

    private suspend fun CoroutineScope.resolveAndStartPlayback(
        track: Track,
        request: PlaybackResolveRequest,
        autoRetryWhenOffline: Boolean
    ) {
        if (track.isPersonalCollectionTrack()) {
            resolvePersonalCollectionPlayback(track, request)
            return
        }
        resolveStandardPlayback(track, request, autoRetryWhenOffline)
    }

    private suspend fun CoroutineScope.resolvePersonalCollectionPlayback(
        track: Track,
        request: PlaybackResolveRequest
    ) {
        val playable = try {
            localDownloadedTrack(track) ?: resolver.resolve(track)
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            if (isCurrentPlaybackRequest(request.id)) {
                publishResolveFailure(track, error, request.id, autoRetryWhenOffline = false)
            }
            return
        }
        if (!isCurrentPlaybackRequest(request.id)) return
        startPlayback(playable, request)
        prefetchAround(playable)
    }

    private suspend fun CoroutineScope.resolveStandardPlayback(
        track: Track,
        request: PlaybackResolveRequest,
        autoRetryWhenOffline: Boolean
    ) {
        val requestId = request.id
        val requestedVideoMode = _state.value.isVideoMode
        val playableTrack = if (requestedVideoMode && !isYoutubeShortTrack(track)) {
            preferredVideoPlaybackTrack(track)
        } else {
            youtubePlayableTrack(track)
        }
        val selectedTrack = playableTrack ?: track
        if (isUnavailableLocalTrack(track)) {
            if (!isCurrentPlaybackRequest(requestId)) return
            handleUnavailableLocalTrack(track)
            return
        }
        val instant = localDownloadedTrack(track) ?: resolver.cached(selectedTrack, requestedVideoMode)
        if (instant != null) {
            if (!isCurrentPlaybackRequest(requestId)) return
            startPlayback(preserveEditorialArtwork(track, instant), request)
            prefetchAround(instant)
            return
        }
        player.stop()
        try {
            val playable = resolveForPlayback(selectedTrack)
            if (!isCurrentPlaybackRequest(requestId)) return
            startPlayback(playable, request)
            prefetchAround(playable)
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            if (!isCurrentPlaybackRequest(requestId)) return
            publishResolveFailure(track, error, requestId, autoRetryWhenOffline)
        }
    }

    private fun CoroutineScope.isCurrentPlaybackRequest(requestId: Long): Boolean =
        isActive && requestId == playRequestId

    private fun publishResolveFailure(
        track: Track,
        error: Throwable,
        requestId: Long,
        autoRetryWhenOffline: Boolean
    ) {
        val retryWhenOnline = autoRetryWhenOffline && !hasInternetCapableNetwork()
        player.stop()
        _state.update {
            it.copy(
                isResolving = false,
                isPlaying = false,
                isAudioRendering = false,
                positionMs = 0L,
                bufferedPositionMs = 0L,
                durationMs = track.durationMs,
                currentTrack = track.copy(streamUrl = ""),
                playerError = if (retryWhenOnline) null else cleanPlaybackError(error)
            )
        }
        if (retryWhenOnline) scheduleOfflineAutoAdvanceRetry(track, requestId)
    }

    private fun hasInternetCapableNetwork(): Boolean {
        val connectivity = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
            ?: return false
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun scheduleOfflineAutoAdvanceRetry(track: Track, requestId: Long) {
        streamRecoveryJob?.cancel()
        streamRecoveryJob = viewModelScope.launch {
            while (isActive && requestId == playRequestId && !hasInternetCapableNetwork()) {
                delay(5_000L)
            }
            if (!isActive || requestId != playRequestId) return@launch
            startResolve(track, autoRetryWhenOffline = true)
        }
    }

    private suspend fun localDownloadedTrack(track: Track): Track? {
        if (track.id.isBlank() || _state.value.isVideoMode) return null
        val entity = withContext(Dispatchers.IO) {
            runCatching { downloadedTracksDao.byTrackId(track.id) }.getOrNull()
        } ?: return null
        if (entity.uri.isBlank()) return null
        val uri = android.net.Uri.parse(entity.uri)
        val readable = withContext(Dispatchers.IO) {
            runCatching {
                when (uri.scheme?.lowercase()) {
                    "content" -> getApplication<Application>().contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                    "file" -> java.io.File(uri.path.orEmpty()).let { it.exists() && it.length() > 0L }
                    else -> false
                }
            }.getOrDefault(false)
        }
        if (!readable) return null
        val offlineArt = entity.artworkUri.ifBlank { entity.artworkUrl }
        return track.copy(
            streamUrl = entity.uri,
            videoStreamUrl = "",
            durationMs = if (track.durationMs > 0L) track.durationMs else entity.durationMs,
            thumbnailUrl = track.thumbnailUrl.ifBlank { offlineArt },
            largeThumbnailUrl = track.largeThumbnailUrl.ifBlank { offlineArt },
            source = "Offline"
        )
    }

    private val exploreCache = ConcurrentHashMap<String, List<Track>>()
    private var musicVideosLoadedLanguage = ""
    private var musicVideosLoadedProfileSignature = ""
    private var musicVideosRequestLanguage = ""
    private var musicVideosRequestProfileSignature = ""
    private var musicVideosRequestGeneration = 0L
    private var musicVideosRetryLanguage = ""
    private var musicVideosRetryAfterMs = 0L
    private var musicVideosFailureCount = 0
    private var musicVideosJob: Job? = null
    private var freshCurrentsLoadedLanguage = ""
    private var freshCurrentsRequestLanguage = ""
    private var freshCurrentsRequestGeneration = 0L
    private var freshCurrentsJob: Job? = null
    private var newReleasesLoadedLanguage = ""
    private var newReleasesLoadedProfileSignature = ""
    private var newReleasesRequestLanguage = ""
    private var newReleasesRequestProfileSignature = ""
    private var newReleasesRequestGeneration = 0L
    private var newReleasesJob: Job? = null
    private var exploreJob: Job? = null
    private var exploreCategoriesLoadedLanguage =
        startupExploreDiscovery?.let { DerbisLanguageCatalog.normalize(startupSettings.languageCode) }.orEmpty()
    private var exploreCategoriesRequestLanguage = ""
    private var exploreCategoriesRequestGeneration = 0L
    private var exploreCategoriesCachedAtMs = startupExploreDiscovery?.savedAtMs ?: 0L
    private var exploreCategoriesJob: Job? = null
    private var exploreDiscoveryPersistJob: Job? = null
    private var exploreArtworkWarmupJob: Job? = null
    private var exploreArtworkWarmupLanguage = ""
    private val exploreArtworkWarmupAttempts = mutableSetOf<String>()
    private val exploreCategoryArtworkRequests = mutableSetOf<String>()
    private val exploreCategoryArtworkSemaphore = Semaphore(2)

    private fun discoveryPreferredArtists(snapshot: DerbisUiState, limit: Int = 24): List<String> = buildList {
        snapshot.currentTrack?.artist?.let(::add)
        addAll(snapshot.followedArtists.map { artist -> artist.name })
        addAll(snapshot.recentListens.map { track -> track.artist })
        addAll(snapshot.favorites.map { track -> track.artist })
        addAll(snapshot.personalOrbitTracks.map { track -> track.artist })
        addAll(snapshot.homeResonanceTracks.map { track -> track.artist })
        addAll(snapshot.charts.map { track -> track.artist })
        snapshot.homeSections.forEach { section -> addAll(section.tracks.map { track -> track.artist }) }
    }
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinctBy { artist -> artist.lowercase(java.util.Locale.ROOT) }
        .take(limit)

    private fun samplesDiscoveryProfileSignature(snapshot: DerbisUiState): String {
        val artists = discoveryPreferredArtists(snapshot, 16)
        val trackIds = buildList {
            snapshot.currentTrack?.id?.let(::add)
            addAll(snapshot.recentListens.take(8).map { track -> track.id })
            addAll(snapshot.favorites.take(8).map { track -> track.id })
            addAll(snapshot.personalOrbitTracks.take(8).map { track -> track.id })
        }.filter(String::isNotBlank).distinct()
        return buildString {
            append(DerbisLanguageCatalog.normalize(snapshot.languageCode))
            append('|').append(artists.joinToString("|"))
            append('|').append(trackIds.joinToString("|"))
        }
    }

    private fun ensureMusicVideosLoaded(force: Boolean = false) {
        val snapshot = _state.value
        val languageCode = snapshot.languageCode
        val profileSignature = samplesDiscoveryProfileSignature(snapshot)
        val sameActiveRequest = musicVideosRequestLanguage == languageCode &&
            musicVideosRequestProfileSignature == profileSignature
        if (musicVideosJob?.isActive == true) {
            if (!force && sameActiveRequest) return
            musicVideosJob?.cancel()
        }
        if (
            !force &&
            musicVideosLoadedLanguage == languageCode &&
            musicVideosLoadedProfileSignature == profileSignature &&
            snapshot.exploreSamples.isNotEmpty()
        ) return
        if (musicVideosRetryLanguage != languageCode) {
            musicVideosRetryLanguage = languageCode
            musicVideosRetryAfterMs = 0L
            musicVideosFailureCount = 0
        }
        if (!force && System.currentTimeMillis() < musicVideosRetryAfterMs) return

        val requestGeneration = ++musicVideosRequestGeneration
        musicVideosRequestLanguage = languageCode
        musicVideosRequestProfileSignature = profileSignature
        val keepVisibleSamples = musicVideosLoadedLanguage == languageCode &&
            musicVideosLoadedProfileSignature == profileSignature
        updateSamplesState(languageCode) { current ->
            current.copy(
                exploreSamples = if (keepVisibleSamples) current.exploreSamples else emptyList(),
                isSamplesLoading = true,
                samplesLoadFailed = false
            )
        }
        musicVideosJob = viewModelScope.launch {
            try {
                if (!force && publishCachedSamples(languageCode, profileSignature, requestGeneration)) return@launch
                refreshSamplesFeed(languageCode, profileSignature, requestGeneration)
            } finally {
                if (musicVideosRequestGeneration == requestGeneration) {
                    updateSamplesState(languageCode) { current ->
                        if (!current.isSamplesLoading) current else current.copy(isSamplesLoading = false)
                    }
                    musicVideosJob = null
                }
            }
        }
    }

    private fun updateSamplesState(languageCode: String, transform: (DerbisUiState) -> DerbisUiState) {
        _state.update { current ->
            if (current.languageCode == languageCode) transform(current) else current
        }
    }

    private suspend fun publishCachedSamples(
        languageCode: String,
        profileSignature: String,
        requestGeneration: Long
    ): Boolean {
        if (_state.value.exploreSamples.isNotEmpty()) return false
        val cached = withContext(Dispatchers.IO) { shortsCache.load(languageCode, profileSignature) }
        if (cached.tracks.isEmpty()) return false
        if (musicVideosRequestGeneration != requestGeneration || _state.value.languageCode != languageCode) return false
        updateSamplesState(languageCode) { current ->
            current.withPublishedSamples(cached.tracks, loading = !cached.isFresh(), failed = false)
        }
        if (!cached.isFresh()) return false
        musicVideosLoadedLanguage = languageCode
        musicVideosLoadedProfileSignature = profileSignature
        return true
    }

    private suspend fun refreshSamplesFeed(
        languageCode: String,
        profileSignature: String,
        requestGeneration: Long
    ) {
        val resolvedFeedTracks = resolveSamplesFeed(samplesDiscoveryInput(_state.value), languageCode)
        if (musicVideosRequestGeneration != requestGeneration || _state.value.languageCode != languageCode) return
        if (resolvedFeedTracks == null) {
            updateSamplesState(languageCode) { current ->
                current.copy(isSamplesLoading = false, samplesLoadFailed = true)
            }
            registerShortsFeedFailure(languageCode)
            return
        }

        musicVideosLoadedLanguage = languageCode
        musicVideosLoadedProfileSignature = profileSignature
        musicVideosRetryLanguage = ""
        musicVideosRetryAfterMs = 0L
        musicVideosFailureCount = 0
        updateSamplesState(languageCode) { current ->
            current.withPublishedSamples(resolvedFeedTracks, loading = false, failed = false)
        }
        enhanceVideoSection(
            videos = resolvedFeedTracks,
            languageCode = languageCode,
            requestGeneration = requestGeneration
        ) { enhanced ->
            updateSamplesState(languageCode) { current ->
                current.withPublishedSamples(enhanced, loading = false, failed = false)
            }
        }
        withContext(Dispatchers.IO) {
            shortsCache.save(
                languageCode = languageCode,
                tracks = resolvedFeedTracks,
                profileSignature = profileSignature
            )
        }
    }

    private fun samplesDiscoveryInput(snapshot: DerbisUiState): SamplesDiscoveryInput {
        val seeds = buildList {
            snapshot.currentTrack?.let { track -> add(track) }
            addAll(snapshot.recentListens)
            addAll(snapshot.favorites)
            addAll(snapshot.personalOrbitTracks)
            addAll(snapshot.homeResonanceTracks)
            addAll(snapshot.exploreTracks)
            addAll(snapshot.charts)
            snapshot.homeSections.forEach { section -> addAll(section.tracks) }
            addAll(snapshot.tracks)
        }
            .distinctBy { track -> track.id }
            .take(48)
        val preferredChannelIds = buildList {
            addAll(snapshot.followedArtists.map { artist -> artist.browseId })
            seeds.forEach { track -> addAll(track.artistBrowseIds) }
        }
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
            .take(20)
        return SamplesDiscoveryInput(
            seeds = seeds,
            preferredArtists = discoveryPreferredArtists(snapshot, 16),
            preferredChannelIds = preferredChannelIds
        )
    }

    private suspend fun resolveSamplesFeed(
        input: SamplesDiscoveryInput,
        languageCode: String
    ): List<Track>? {
        val feed = try {
            shortsRepository.feed(
                seeds = input.seeds,
                languageCode = languageCode,
                preferredArtists = input.preferredArtists,
                preferredChannelIds = input.preferredChannelIds,
                limit = EXPLORE_SHORTS_FEED_LIMIT
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Timber.w(error, "YouTube Shorts feed failed for %s", languageCode)
            null
        }
        if (feed == null || !feed.isConclusive || feed.tracks.isEmpty()) return null
        return feed.tracks
    }

    private fun registerShortsFeedFailure(languageCode: String) {
        if (musicVideosRetryLanguage != languageCode) {
            musicVideosRetryLanguage = languageCode
            musicVideosFailureCount = 0
        }
        musicVideosFailureCount = (musicVideosFailureCount + 1).coerceAtMost(5)
        musicVideosRetryAfterMs = System.currentTimeMillis() +
            youtubeShortsRetryDelayMs(musicVideosFailureCount)
    }

    private fun ensureFreshCurrentsLoaded(force: Boolean = false) {
        val snapshot = _state.value
        val languageCode = snapshot.languageCode
        if (freshCurrentsJob?.isActive == true) {
            if (shouldReuseFreshCurrentsRequest(freshCurrentsRequestLanguage, languageCode, force)) return
            freshCurrentsJob?.cancel()
        }
        if (!force && freshCurrentsLoadedLanguage == languageCode && snapshot.exploreFreshTracks.isNotEmpty()) return

        val requestGeneration = ++freshCurrentsRequestGeneration
        freshCurrentsRequestLanguage = languageCode
        _state.update { current ->
            if (current.languageCode != languageCode) current
            else current.copy(
                exploreFreshTracks = if (freshCurrentsLoadedLanguage == languageCode) current.exploreFreshTracks else emptyList(),
                exploreWorldFreshTracks = if (freshCurrentsLoadedLanguage == languageCode) current.exploreWorldFreshTracks else emptyList(),
                isFreshCurrentsLoading = true
            )
        }
        freshCurrentsJob = viewModelScope.launch {
            try {
                val market = ChartsCatalog.defaultRegionForLanguage(languageCode).country
                val tracks = try {
                    chartsRepository.freshCurrentTracks(country = market, limit = 24)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    Timber.w(error, "Fresh currents failed for %s", market)
                    emptyList()
                }
                if (freshCurrentsRequestGeneration != requestGeneration || _state.value.languageCode != languageCode) return@launch
                if (tracks.isNotEmpty()) freshCurrentsLoadedLanguage = languageCode
                val worldTracks = try {
                    chartsRepository.worldFreshTracks(country = market, localTracks = tracks)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    Timber.w(error, "World fresh currents failed for %s", market)
                    emptyList()
                }
                if (freshCurrentsRequestGeneration != requestGeneration || _state.value.languageCode != languageCode) return@launch
                _state.update { current ->
                    if (current.languageCode != languageCode) current
                    else current.copy(
                        exploreFreshTracks = tracks,
                        exploreWorldFreshTracks = worldTracks,
                        exploreTracks = if (current.exploreZoneId == ExploreCatalog.NEW_RELEASES_ZONE_ID) tracks else current.exploreTracks,
                        isFreshCurrentsLoading = false,
                        isExploreLoading = if (current.exploreZoneId == ExploreCatalog.NEW_RELEASES_ZONE_ID) false else current.isExploreLoading
                    )
                }
                val appleTracks = appleArtworkFeed(tracks, market)
                if (freshCurrentsRequestGeneration != requestGeneration || _state.value.languageCode != languageCode) return@launch
                if (appleTracks !== tracks) {
                    _state.update { current ->
                        if (current.languageCode != languageCode) current
                        else current.copy(
                            exploreFreshTracks = appleTracks,
                            exploreTracks = if (current.exploreZoneId == ExploreCatalog.NEW_RELEASES_ZONE_ID) {
                                appleTracks
                            } else {
                                current.exploreTracks
                            }
                        )
                    }
                }
                val appleWorldTracks = appleArtworkFeed(worldTracks, market)
                if (freshCurrentsRequestGeneration != requestGeneration || _state.value.languageCode != languageCode) return@launch
                if (appleWorldTracks !== worldTracks) {
                    _state.update { current ->
                        if (current.languageCode != languageCode) current
                        else current.copy(exploreWorldFreshTracks = appleWorldTracks)
                    }
                }
                if (appleTracks.isNotEmpty()) refreshOfficialMetadataBatch(appleTracks, 8)
                if (appleWorldTracks.isNotEmpty()) refreshOfficialMetadataBatch(appleWorldTracks, 6)
            } finally {
                if (freshCurrentsRequestGeneration == requestGeneration) {
                    _state.update { current ->
                        if (current.languageCode == languageCode && current.isFreshCurrentsLoading) {
                            current.copy(isFreshCurrentsLoading = false)
                        } else current
                    }
                    freshCurrentsJob = null
                }
            }
        }
    }

    private suspend fun appleArtworkFeed(tracks: List<Track>, market: String): List<Track> {
        if (tracks.isEmpty()) return tracks
        val targets = tracks.take(FRESH_APPLE_ARTWORK_LIMIT)
        val resolved = coroutineScope {
            targets.map { track ->
                async {
                    try {
                        officialArtworkRepository.find(track, market)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Throwable) {
                        Timber.w(error, "Apple artwork failed for %s", track.title)
                        null
                    }
                }
            }.awaitAll()
        }
        if (resolved.all { it == null }) return tracks
        val upgraded = targets.mapIndexed { index, track ->
            resolved[index]?.let { apple -> track.withAppleArtwork(apple) } ?: track
        }
        return upgraded + tracks.drop(targets.size)
    }

    private fun Track.withAppleArtwork(apple: OfficialArtworkRepository.OfficialArtwork): Track {
        val thumbnail = apple.thumbnailUrl.trim()
        val large = apple.largeThumbnailUrl.trim().ifBlank { thumbnail }
        if (thumbnail.isBlank()) return this
        return copy(
            album = apple.album.ifBlank { album },
            thumbnailUrl = thumbnail,
            largeThumbnailUrl = large,
            isrc = isrc.ifBlank { apple.isrc },
            upc = upc.ifBlank { apple.upc },
            releaseDate = apple.releaseDate.ifBlank { releaseDate },
            year = apple.year.ifBlank { year },
            albumArtist = apple.albumArtist.ifBlank { albumArtist },
            trackTotal = apple.trackTotal.takeIf { it > 0 } ?: trackTotal,
            discTotal = apple.discTotal.takeIf { it > 0 } ?: discTotal,
            appleSongId = apple.appleSongId.ifBlank { appleSongId },
            appleAlbumId = apple.appleAlbumId.ifBlank { appleAlbumId },
            canonicalAlbumUrl = apple.canonicalAlbumUrl.ifBlank { canonicalAlbumUrl },
            explicit = explicit || apple.explicit,
            metadataProvider = apple.provider.ifBlank { metadataProvider },
            metadataConfidence = maxOf(metadataConfidence, officialMetadataConfidence(apple.score))
        )
    }

    private fun ensureOfficialNewReleasesLoaded(force: Boolean = false) {
        val snapshot = _state.value
        val languageCode = snapshot.languageCode
        val preferredArtists = discoveryPreferredArtists(snapshot, 24)
        val profileSignature = buildString {
            append(DerbisLanguageCatalog.normalize(languageCode))
            append('|').append(preferredArtists.joinToString("|"))
        }
        val sameActiveRequest = newReleasesRequestLanguage == languageCode &&
            newReleasesRequestProfileSignature == profileSignature
        if (newReleasesJob?.isActive == true) {
            if (!force && sameActiveRequest) return
            newReleasesJob?.cancel()
        }
        if (
            !force &&
            newReleasesLoadedLanguage == languageCode &&
            newReleasesLoadedProfileSignature == profileSignature &&
            snapshot.exploreNewReleases.isNotEmpty()
        ) return

        val requestGeneration = ++newReleasesRequestGeneration
        newReleasesRequestLanguage = languageCode
        newReleasesRequestProfileSignature = profileSignature
        _state.update { current ->
            if (current.languageCode != languageCode) current
            else current.copy(
                exploreNewReleases = if (
                    newReleasesLoadedLanguage == languageCode &&
                    newReleasesLoadedProfileSignature == profileSignature
                ) current.exploreNewReleases else emptyList(),
                isNewReleasesLoading = true,
                newReleasesLoadFailed = false
            )
        }
        newReleasesJob = viewModelScope.launch {
            try {
                val market = ChartsCatalog.defaultRegionForLanguage(languageCode).country
                val editorialReleases = try {
                    chartsRepository.newReleaseAlbums(country = market, limit = 48)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    Timber.w(error, "Localized editorial releases failed for %s", market)
                    emptyList()
                }
                val releases = prioritizeNewReleasesForUser(
                    releases = editorialReleases,
                    preferredArtists = preferredArtists,
                    limit = 48
                ).ifEmpty {
                    try {
                        repository.newReleases(
                            languageCode = languageCode,
                            limit = 48,
                            preferredArtists = preferredArtists
                        )
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Throwable) {
                        Timber.w(error, "Personalized new releases fallback failed for %s", languageCode)
                        emptyList()
                    }
                }
                if (newReleasesRequestGeneration != requestGeneration || _state.value.languageCode != languageCode) return@launch
                if (releases.isNotEmpty()) {
                    newReleasesLoadedLanguage = languageCode
                    newReleasesLoadedProfileSignature = profileSignature
                }
                _state.update { current ->
                    if (current.languageCode != languageCode) current
                    else current.copy(
                        exploreNewReleases = releases,
                        isNewReleasesLoading = false,
                        newReleasesLoadFailed = releases.isEmpty()
                    )
                }
            } finally {
                if (newReleasesRequestGeneration == requestGeneration) {
                    _state.update { current ->
                        if (current.languageCode == languageCode && current.isNewReleasesLoading) {
                            current.copy(isNewReleasesLoading = false)
                        } else current
                    }
                    newReleasesJob = null
                }
            }
        }
    }

    fun ensureExplore(strings: DerbisStrings) {
        if (_state.value.exploreZoneId == null && _state.value.exploreCategoryParams == null) {
            selectExploreZone(ExploreCatalog.getZones(strings).first())
        }
        editorialChartsRepository.warm()
        ensureExploreCategoriesLoaded()
        warmExploreDiscoveryArtwork()
        ensureFreshCurrentsLoaded()
        ensureOfficialNewReleasesLoaded()
    }

    fun selectExploreZone(zone: ExploreZone) {
        exploreJob?.cancel()
        if (zone.id == ExploreCatalog.NEW_RELEASES_ZONE_ID) {
            _state.update { current ->
                current.copy(
                    exploreZoneId = zone.id,
                    exploreCategoryParams = null,
                    exploreTracks = current.exploreFreshTracks,
                    isExploreLoading = current.isFreshCurrentsLoading
                )
            }
            ensureFreshCurrentsLoaded()
            return
        }
        val languageCode = _state.value.languageCode
        val cacheKey = "zone:$languageCode:${zone.id}"
        val cached = exploreCache[cacheKey]
        _state.update { current ->
            current.copy(
                exploreZoneId = zone.id,
                exploreCategoryParams = null,
                exploreTracks = cached.orEmpty(),
                isExploreLoading = cached == null
            )
        }
        cached?.let { cachedTracks ->
            refreshOfficialMetadataBatch(cachedTracks, 8)
            return
        }
        exploreJob = viewModelScope.launch {
            val results = try {
                repository.exploreZone(zone.id, zone.query, languageCode, 24)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                Timber.w(error, "Editorial Explore zone failed for %s", zone.id)
                emptyList()
            }
            if (results.isNotEmpty()) exploreCache[cacheKey] = results
            if (
                _state.value.exploreZoneId != zone.id ||
                _state.value.exploreCategoryParams != null ||
                _state.value.languageCode != languageCode
            ) return@launch
            _state.update { it.copy(exploreTracks = results, isExploreLoading = false) }
            refreshOfficialMetadataBatch(results, 8)
        }
    }

    private fun mergeExploreEditorialFallback(
        editorial: List<Track>,
        fallback: List<Track>,
        limit: Int
    ): List<Track> {
        val output = LinkedHashMap<String, Track>()
        (editorial + fallback).forEach { track ->
            val key = DerbisPersonalOrbit.identityKey(track).ifBlank { "id:${track.id}" }
            output.putIfAbsent(key, track)
        }
        return output.values.take(limit.coerceAtLeast(1))
    }

    fun selectExploreCategory(category: ExploreCategory) {
        val params = category.params
        if (params.isBlank() || category.title.isBlank()) return
        exploreJob?.cancel()
        val languageCode = _state.value.languageCode
        val cacheKey = "provider:$languageCode:$params"
        val cached = exploreCache[cacheKey]
        _state.update { current ->
            current.copy(
                exploreZoneId = null,
                exploreCategoryParams = params,
                exploreTracks = cached.orEmpty(),
                isExploreLoading = cached == null
            )
        }
        cached?.let { cachedTracks ->
            refreshOfficialMetadataBatch(cachedTracks, 8)
            return
        }
        exploreJob = viewModelScope.launch {
            val editorial = try {
                editorialChartsRepository.exploreCollection(params, 24)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                Timber.w(error, "Spotify editorial Explore category failed")
                null
            }
            val editorialTracks = editorial?.tracks.orEmpty()
            val results = if (editorialTracks.size >= EXPLORE_EDITORIAL_MIN_TRACKS) {
                editorialTracks
            } else {
                val providerTracks = try {
                    repository.exploreCategory(params, languageCode, 24)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    Timber.w(error, "Provider Explore category failed")
                    emptyList()
                }
                mergeExploreEditorialFallback(
                    editorial = editorialTracks,
                    fallback = providerTracks,
                    limit = 24
                )
            }
            if (results.isNotEmpty()) exploreCache[cacheKey] = results
            val editorialArtwork = editorial?.artworkUrl.orEmpty()
            if (editorialArtwork.isNotBlank() && _state.value.languageCode == languageCode) {
                _state.update { current ->
                    current.copy(
                        exploreCategoryArtwork = current.exploreCategoryArtwork +
                            (params to editorialArtwork)
                    )
                }
                schedulePersistExploreDiscovery(languageCode)
            }
            if (
                _state.value.exploreCategoryParams != params ||
                _state.value.exploreZoneId != null ||
                _state.value.languageCode != languageCode
            ) return@launch
            _state.update { current -> current.copy(exploreTracks = results, isExploreLoading = false) }
            refreshOfficialMetadataBatch(results, 8)
        }
    }

    fun ensureExploreTrackArtwork(track: Track) {
        enqueueOfficialMetadata(listOf(track), 1, false)
    }

    fun ensureExploreCategoryArtwork(params: String, allowTrackFallback: Boolean) {
        if (params.isBlank() || !_state.value.exploreCategoryArtwork[params].isNullOrBlank()) return
        val languageCode = _state.value.languageCode
        viewModelScope.launch {
            resolveExploreCategoryArtwork(
                params = params,
                languageCode = languageCode,
                allowTrackFallback = allowTrackFallback
            )
        }
    }

    private suspend fun resolveExploreCategoryArtwork(
        params: String,
        languageCode: String,
        allowTrackFallback: Boolean
    ) {
        if (
            params.isBlank() ||
            _state.value.languageCode != languageCode ||
            !_state.value.exploreCategoryArtwork[params].isNullOrBlank()
        ) return

        val mode = if (allowTrackFallback) "deep" else "shallow"
        val requestKey = "$languageCode:$params:$mode"
        if (!exploreCategoryArtworkRequests.add(requestKey)) return
        try {
            val editorialArtwork = editorialChartsRepository
                .exploreCollection(params, 1)
                ?.artworkUrl
                .orEmpty()
            val artwork = editorialArtwork.ifBlank {
                exploreCategoryArtworkSemaphore.withPermit {
                    repository.moodCategoryArtwork(
                        params = params,
                        languageCode = languageCode,
                        allowTrackFallback = allowTrackFallback
                    )
                }
            }
            if (artwork.isNotBlank() && _state.value.languageCode == languageCode) {
                _state.update { current ->
                    if (!current.exploreCategoryArtwork[params].isNullOrBlank()) current
                    else current.copy(
                        exploreCategoryArtwork = current.exploreCategoryArtwork + (params to artwork)
                    )
                }
                schedulePersistExploreDiscovery(languageCode)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Timber.w(error, "Provider Explore category artwork failed")
        } finally {
            exploreCategoryArtworkRequests.remove(requestKey)
        }
    }

    private fun warmExploreDiscoveryArtwork() {
        val snapshot = _state.value
        val languageCode = snapshot.languageCode
        val missing = snapshot.exploreCategories
            .filter { category ->
                category.params.isNotBlank() &&
                    snapshot.exploreCategoryArtwork[category.params].isNullOrBlank() &&
                    "$languageCode:${category.params}" !in exploreArtworkWarmupAttempts
            }
        if (missing.isEmpty()) return
        if (exploreArtworkWarmupJob?.isActive == true && exploreArtworkWarmupLanguage == languageCode) return

        exploreArtworkWarmupJob?.cancel()
        exploreArtworkWarmupLanguage = languageCode
        exploreArtworkWarmupJob = viewModelScope.launch {
            val prioritized = missing.sortedWith(
                compareBy<ExploreCategory> { category -> if (category.sectionIndex == 0) 0 else 1 }
                    .thenBy { category -> category.sectionIndex }
            )
            coroutineScope {
                prioritized.mapIndexed { index, category ->
                    async {
                        exploreArtworkWarmupAttempts += "$languageCode:${category.params}"
                        resolveExploreCategoryArtwork(
                            params = category.params,
                            languageCode = languageCode,
                            allowTrackFallback = category.sectionIndex == 0 &&
                                index < EXPLORE_DISCOVERY_DEEP_WARMUP_LIMIT
                        )
                    }
                }.awaitAll()
            }
            if (_state.value.languageCode == languageCode) {
                schedulePersistExploreDiscovery(languageCode)
            }
            exploreArtworkWarmupJob = null
            if (_state.value.languageCode == languageCode) {
                warmExploreDiscoveryArtwork()
            }
        }
    }

    private fun schedulePersistExploreDiscovery(languageCode: String) {
        exploreDiscoveryPersistJob?.cancel()
        exploreDiscoveryPersistJob = viewModelScope.launch {
            delay(350L)
            val current = _state.value
            if (current.languageCode != languageCode || current.exploreCategories.isEmpty()) return@launch
            preferences.saveExploreDiscovery(
                categories = current.exploreCategories,
                artwork = current.exploreCategoryArtwork,
                languageCode = languageCode,
                savedAtMs = exploreCategoriesCachedAtMs
            )
        }
    }

    private fun ensureExploreCategoriesLoaded() {
        val languageCode = _state.value.languageCode
        if (exploreCategoriesJob?.isActive == true) {
            if (exploreCategoriesRequestLanguage == languageCode) return
            exploreCategoriesJob?.cancel()
        }
        val hasCachedCategories =
            exploreCategoriesLoadedLanguage == languageCode && _state.value.exploreCategories.isNotEmpty()
        val cacheAgeMs = System.currentTimeMillis() - exploreCategoriesCachedAtMs
        if (
            hasCachedCategories &&
            exploreCategoriesCachedAtMs > 0L &&
            cacheAgeMs in 0 until EXPLORE_DISCOVERY_CACHE_TTL_MS
        ) return

        val requestGeneration = ++exploreCategoriesRequestGeneration
        exploreCategoriesRequestLanguage = languageCode
        markExploreCategoriesLoading(languageCode)
        exploreCategoriesJob = viewModelScope.launch {
            try {
                val categories = fetchExploreCategories(languageCode)
                publishExploreCategories(languageCode, requestGeneration, categories)
            } finally {
                finishExploreCategoriesRequest(languageCode, requestGeneration)
            }
        }
    }

    private fun markExploreCategoriesLoading(languageCode: String) {
        _state.update { current ->
            if (current.languageCode != languageCode) {
                current
            } else {
                current.copy(
                    exploreCategories = current.exploreCategories,
                    isExploreCategoriesLoading = current.exploreCategories.isEmpty()
                )
            }
        }
    }

    private suspend fun fetchExploreCategories(languageCode: String): List<ExploreCategory> = try {
        repository.moodCategories(languageCode)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Timber.w(error, "Provider Explore categories failed for %s", languageCode)
        emptyList()
    }.asSequence()
        .filter { category -> category.title.isNotBlank() && category.params.isNotBlank() }
        .distinctBy { category -> category.params }
        .toList()

    private fun publishExploreCategories(
        languageCode: String,
        requestGeneration: Long,
        categories: List<ExploreCategory>
    ) {
        if (
            exploreCategoriesRequestGeneration != requestGeneration ||
            _state.value.languageCode != languageCode
        ) return
        if (categories.isNotEmpty()) {
            exploreCategoriesLoadedLanguage = languageCode
            exploreCategoriesCachedAtMs = System.currentTimeMillis()
        }
        _state.update { current ->
            if (current.languageCode == languageCode) {
                current.copy(
                    exploreCategories = categories.ifEmpty { current.exploreCategories },
                    isExploreCategoriesLoading = false
                )
            } else {
                current
            }
        }
        if (categories.isNotEmpty()) {
            schedulePersistExploreDiscovery(languageCode)
            warmExploreDiscoveryArtwork()
        }
    }

    private fun finishExploreCategoriesRequest(languageCode: String, requestGeneration: Long) {
        if (exploreCategoriesRequestGeneration != requestGeneration) return
        _state.update { current ->
            if (current.languageCode == languageCode && current.isExploreCategoriesLoading) {
                current.copy(isExploreCategoriesLoading = false)
            } else {
                current
            }
        }
        exploreCategoriesJob = null
    }

    fun playDownloaded(download: DownloadedTrack) {
        if (download.uri.isBlank()) {
            _state.update { it.copy(playerError = "File offline non disponibile") }
            return
        }
        val artModel = download.artworkUri.ifBlank { download.artworkUrl }
        val track = Track(
            id = download.trackId.ifBlank { "offline-${download.id}" },
            title = download.title,
            artist = download.artist,
            album = download.album,
            durationMs = download.durationMs,
            streamUrl = download.uri,
            videoUrl = "",
            thumbnailUrl = artModel,
            largeThumbnailUrl = artModel,
            source = "Offline",
            moodTags = emptySet(),
            energy = 0,
            vocal = 0,
            replayScore = 0,
            cacheScore = 0,
            accentStart = 0,
            accentEnd = 0
        )
        leaveLiveRadioQueue()
        _state.update { it.copy(isVideoMode = false) }
        loopCurrentQueueOnCompletion = false
        val endlessEnabled = preferences.isEndlessListeningEnabled()
        queueEngine.replace(listOf(track), 0, keepPlaybackModes = true, radioEnabled = endlessEnabled)
        restartExplicitTrackAtBeginning()
        radioJob?.cancel()
        if (endlessEnabled) {
            beginRadioSession()
            ensureRadioTail(force = true)
        } else {
            radioSession.set(null)
        }
        queueIndex = 0
        startResolve(track)
    }

    /**
     * A direct row/card/queue selection must never inherit the saved cursor of the previous song.
     * Deliberate resume paths (pause, application restore, queue-space switches and Jam sync) do
     * not call this helper and retain their explicitly supplied position.
     */
    private fun restartExplicitTrackAtBeginning() {
        val startPositionMs = explicitTrackStartPositionMs()
        pendingSeekMs = startPositionMs
        queueEngine.updatePosition(startPositionMs)
    }

    private fun resumePositionFor(track: Track): Long =
        if (track.isLiveRadio()) 0L else resumeStartPositionMs(pendingSeekMs, track.durationMs)

    private fun startPlayback(playable: Track, request: PlaybackResolveRequest) {
        if (request.id != playRequestId) return
        consecutiveUnavailableLocalSkips = 0
        // A notification/Bluetooth pause can arrive while this request is resolving. Prepare its
        // result paused instead of briefly playing it and then attempting to pause afterwards.
        val startPaused = shouldStartPlaybackPaused(request, playRequestId) || PlaybackService.isExplicitPauseActive
        val queueSnapshot = queueEngine.state.value
        val selectedIndex = queueSnapshot.currentIndex
        val queuedEntryId = queueSnapshot.tracks.getOrNull(selectedIndex)?.playlistEntryId.orEmpty()
        val resolved = playable.copy(playlistEntryId = queuedEntryId.ifBlank { playable.playlistEntryId })
        if (selectedIndex >= 0) queueEngine.updateTrackAt(selectedIndex, resolved)
        if (queueEngine.state.value.radioEnabled) {
            val activeSession = radioSession.get()?.takeIf { it.isActiveFor(queueEngine.state.value) }
            val needsResolvedSeed = activeSession == null || activeSession.radioId.isBlank()
            if (needsResolvedSeed) {
                // Resolving replaces the editorial seed with its playable source. Restart the
                // initial request from this stable entry even if the safe fallback appended while
                // resolution was underway; established radio sessions retain their continuation
                // across subsequent track changes.
                radioJob?.cancel()
                beginRadioSession()
                ensureRadioTail(force = true)
            } else {
                ensureRadioTail(force = false)
            }
        }
        repository.replace(resolved)
        val resumeMs = resumePositionFor(resolved)
        if (startPaused) {
            player.replaceSource(
                track = resolved,
                positionMs = resumeMs,
                videoMode = _state.value.isVideoMode,
                playWhenReady = false
            )
        } else {
            player.play(resolved, _state.value.isVideoMode, startPositionMs = resumeMs)
        }
        queueEngine.updatePosition(resumeMs)
        pendingSeekMs = 0L
        _state.update {
            it.copy(
                currentTrack = resolved,
                selectedVideoSubtitleId = null,
                tracks = mergeTracks(it.tracks, listOf(resolved)),
                searchResults = mergeTracks(it.searchResults, listOf(resolved)),
                activeLyric = lyricsEngine.currentLine(resumeMs, it.lyrics),
                isPlaying = !startPaused,
                isAudioRendering = false,
                isResolving = false,
                durationMs = effectiveDuration(resolved),
                positionMs = resumeMs,
                cacheReport = repository.cacheReport(),
                playerError = null
            )
        }
        handlePlaybackStartSideEffects(resolved, startPaused)
        refreshMotionArtworkAround(resolved)
        refreshVideoQualityState(resolved)
        prefetchAlternateMode(resolved, _state.value.isVideoMode)
        if (_state.value.selectedTab == DerbisTab.Player) {
            refreshYoutubeEngagement(resolved)
        }
        updateWidget()
    }

    private fun handlePlaybackStartSideEffects(track: Track, startPaused: Boolean) {
        val key = playbackIdentity(track)
        if (!shouldDispatchPlaybackStartSideEffects(startPaused)) {
            deferredPlaybackStartSideEffectsKey = key
            return
        }
        deferredPlaybackStartSideEffectsKey = null
        dispatchPlaybackStartSideEffects(track)
    }

    private fun commitDeferredPlaybackStartSideEffectsIfNeeded(track: Track) {
        val key = playbackIdentity(track)
        if (deferredPlaybackStartSideEffectsKey != key) return
        deferredPlaybackStartSideEffectsKey = null
        dispatchPlaybackStartSideEffects(track)
    }

    private fun dispatchPlaybackStartSideEffects(track: Track) {
        if (track.isLiveRadio()) return
        recordPlaybackHistory(track)
        beginListenSession(track)
        recordSmartPlayback(track)
        fetchSponsorSegments(track)
    }

    private fun refreshYoutubeEngagement(track: Track) {
        if (track.isLiveRadio() || track.source.equals("Offline", ignoreCase = true)) return
        val videoId = youtubeEngagementVideoId(track)
        if (videoId.isBlank()) return
        val generation = prepareYoutubeEngagement(videoId)

        refreshYoutubeDislikeEstimate(videoId, generation)
        refreshYoutubeCommentsSummary(videoId, generation)

        youtubeEngagementJob?.cancel()
        if (track.youtubeLikeCount >= 0L && track.youtubeViewCount >= 0L) return
        val requestId = playRequestId
        youtubeEngagementJob = viewModelScope.launch {
            val enriched = resolver.enrichYoutubeEngagement(track)
            if (!isActive || requestId != playRequestId) return@launch
            if (!isYoutubeEngagementRequestCurrent(videoId, generation)) return@launch
            val current = _state.value.currentTrack ?: return@launch
            if (!samePlayableTrack(current, enriched)) return@launch
            val merged = current.copy(
                youtubeLikeCount = enriched.youtubeLikeCount.takeIf { it >= 0L } ?: current.youtubeLikeCount,
                youtubeViewCount = enriched.youtubeViewCount.takeIf { it >= 0L } ?: current.youtubeViewCount
            )
            if (merged.youtubeLikeCount == current.youtubeLikeCount && merged.youtubeViewCount == current.youtubeViewCount) return@launch
            val selectedIndex = queueEngine.state.value.currentIndex
            if (selectedIndex >= 0) queueEngine.updateTrackAt(selectedIndex, merged)
            repository.replace(merged)
            _state.update {
                it.copy(
                    currentTrack = merged,
                    tracks = mergeTracks(it.tracks, listOf(merged)),
                    searchResults = mergeTracks(it.searchResults, listOf(merged))
                )
            }
        }
    }

    private fun prepareYoutubeEngagement(videoId: String): Long {
        val current = _state.value.youtubeEngagement
        if (current.videoId == videoId) return youtubeEngagementGeneration.get()
        val generation = youtubeEngagementGeneration.incrementAndGet()
        youtubeCommentContinuationHistory.clear()
        lastLiveChatPageAtMs = 0L
        _state.update { state ->
            state.copy(youtubeEngagement = YoutubeEngagementState(videoId = videoId))
        }
        return generation
    }

    private fun isYoutubeEngagementRequestCurrent(videoId: String, generation: Long): Boolean {
        if (generation != youtubeEngagementGeneration.get()) return false
        val snapshot = _state.value
        if (snapshot.youtubeEngagement.videoId != videoId) return false
        val current = snapshot.currentTrack ?: return false
        return youtubeEngagementVideoId(current) == videoId
    }

    private fun isYoutubeCommentsRequestCurrent(videoId: String, generation: Long): Boolean {
        return isYoutubeCommentsRequestCurrent(
            videoId = videoId,
            generation = generation,
            currentGeneration = youtubeEngagementGeneration.get(),
            state = _state.value
        )
    }

    private fun refreshYoutubeDislikeEstimate(videoId: String, generation: Long) {
        val current = _state.value.youtubeEngagement
        if (current.videoId != videoId || current.dislikeEstimateLoading || current.dislikeEstimateAvailable) return
        youtubeDislikeJob?.cancel()
        _state.update { state ->
            if (state.youtubeEngagement.videoId != videoId) state else state.copy(
                youtubeEngagement = state.youtubeEngagement.copy(
                    dislikeEstimateLoading = true,
                    dislikeEstimateError = null
                )
            )
        }
        youtubeDislikeJob = viewModelScope.launch {
            val result = returnYoutubeDislikeRepository.estimate(videoId)
            if (!isActive || !isYoutubeEngagementRequestCurrent(videoId, generation)) return@launch
            _state.update { state ->
                if (state.youtubeEngagement.videoId != videoId) return@update state
                val updated = when (result) {
                    is ReturnYoutubeDislikeResult.Available -> {
                        if (result.estimate.deleted) {
                            state.youtubeEngagement.copy(
                                estimatedDislikeCount = -1L,
                                dislikeEstimateLoading = false,
                                dislikeEstimateAvailable = false,
                                dislikeEstimateError = null
                            )
                        } else {
                            state.youtubeEngagement.copy(
                                estimatedDislikeCount = result.estimate.dislikes,
                                dislikeEstimateLoading = false,
                                dislikeEstimateAvailable = true,
                                dislikeEstimateError = null
                            )
                        }
                    }
                    ReturnYoutubeDislikeResult.NotFound -> state.youtubeEngagement.copy(
                        estimatedDislikeCount = -1L,
                        dislikeEstimateLoading = false,
                        dislikeEstimateAvailable = false,
                        dislikeEstimateError = null
                    )
                    is ReturnYoutubeDislikeResult.RateLimited -> state.youtubeEngagement.copy(
                        estimatedDislikeCount = -1L,
                        dislikeEstimateLoading = false,
                        dislikeEstimateAvailable = false,
                        dislikeEstimateError = "rate_limited"
                    )
                    is ReturnYoutubeDislikeResult.Failed -> state.youtubeEngagement.copy(
                        estimatedDislikeCount = -1L,
                        dislikeEstimateLoading = false,
                        dislikeEstimateAvailable = false,
                        dislikeEstimateError = "unavailable"
                    )
                }
                state.copy(youtubeEngagement = updated)
            }
        }
    }

    private fun refreshYoutubeCommentsSummary(videoId: String, generation: Long, force: Boolean = false) {
        val comments = _state.value.youtubeEngagement.comments
        if (
            comments.videoId == videoId &&
            !force &&
            (comments.loading || comments.loaded || comments.disabled)
        ) return

        youtubeCommentsJob?.cancel()
        _state.update { state ->
            if (state.youtubeEngagement.videoId != videoId) state else state.copy(
                youtubeEngagement = state.youtubeEngagement.copy(
                    comments = state.youtubeEngagement.comments.copy(
                        videoId = videoId,
                        loading = true,
                        error = null
                    )
                )
            )
        }
        youtubeCommentsJob = viewModelScope.launch {
            val result = youtubeCommentsRepository.initial(videoId, forceRefresh = force)
            if (!isActive || !isYoutubeCommentsRequestCurrent(videoId, generation)) return@launch
            if (result !is YoutubeCommentsResult.Failed) youtubeCommentContinuationHistory.clear()
            if (result is YoutubeCommentsResult.Available && result.page.liveChat) {
                lastLiveChatPageAtMs = SystemClock.elapsedRealtime()
            }
            _state.update { state ->
                state.withYoutubeCommentsResultIfCurrent(
                    videoId = videoId,
                    generation = generation,
                    currentGeneration = youtubeEngagementGeneration.get(),
                    result = result
                )
            }
        }
    }

    fun openYoutubeComments() {
        val track = _state.value.currentTrack ?: return
        openYoutubeCommentsFor(track)
    }

    fun openYoutubeCommentsFor(track: Track) {
        val videoId = youtubeEngagementVideoId(track)
        if (videoId.isBlank()) return
        val generation = prepareYoutubeEngagement(videoId)
        _state.update { state ->
            state.copy(
                youtubeEngagement = state.youtubeEngagement.copy(
                    videoId = videoId,
                    comments = state.youtubeEngagement.comments.copy(
                        videoId = videoId,
                        visible = true
                    )
                )
            )
        }
        val comments = _state.value.youtubeEngagement.comments
        if (!comments.loaded && !comments.loading && !comments.disabled) {
            refreshYoutubeCommentsSummary(videoId, generation, force = true)
        }
    }

    fun closeYoutubeComments() {
        _state.update { state ->
            state.copy(
                youtubeEngagement = state.youtubeEngagement.copy(
                    comments = state.youtubeEngagement.comments.copy(visible = false)
                )
            )
        }
    }

    fun retryYoutubeComments() {
        val videoId = _state.value.youtubeEngagement.videoId
        if (videoId.isBlank()) return
        val generation = prepareYoutubeEngagement(videoId)
        refreshYoutubeCommentsSummary(videoId, generation, force = true)
    }

    fun loadMoreYoutubeComments() {
        loadMoreYoutubeComments(forceRefresh = false)
    }

    fun retryYoutubeCommentsPage() {
        loadMoreYoutubeComments(forceRefresh = true)
    }

    private fun rememberYoutubeCommentContinuation(token: String) {
        youtubeCommentContinuationHistory += token
        while (youtubeCommentContinuationHistory.size > MAX_YOUTUBE_COMMENT_CONTINUATIONS) {
            val oldest = youtubeCommentContinuationHistory.firstOrNull() ?: break
            youtubeCommentContinuationHistory.remove(oldest)
        }
    }

    private fun loadMoreYoutubeComments(forceRefresh: Boolean) {
        val engagement = _state.value.youtubeEngagement
        val comments = engagement.comments
        val videoId = engagement.videoId
        val token = comments.nextToken
        if (
            videoId.isBlank() ||
            token.isBlank() ||
            comments.loadingMore ||
            (!forceRefresh && comments.error != null)
        ) return
        val generation = youtubeEngagementGeneration.get()
        youtubeCommentsPageJob?.cancel()
        _state.update { state ->
            if (state.youtubeEngagement.videoId != videoId) state else state.copy(
                youtubeEngagement = state.youtubeEngagement.copy(
                    comments = state.youtubeEngagement.comments.copy(loadingMore = true, error = null)
                )
            )
        }
        youtubeCommentsPageJob = viewModelScope.launch {
            if (comments.liveChat) {
                val pollIntervalMs = youtubeLiveChatPollIntervalMs(comments.nextPollDelayMs)
                val elapsed = SystemClock.elapsedRealtime() - lastLiveChatPageAtMs
                if (elapsed < pollIntervalMs) {
                    delay(pollIntervalMs - elapsed)
                }
            }
            val result = youtubeCommentsRepository.more(
                videoId = videoId,
                continuationToken = token,
                pageUrl = comments.nextPageUrl,
                forceRefresh = forceRefresh
            )
            if (!isActive || !isYoutubeCommentsRequestCurrent(videoId, generation)) return@launch
            if (comments.liveChat) {
                lastLiveChatPageAtMs = SystemClock.elapsedRealtime()
            }
            _state.update { state ->
                if (!isYoutubeCommentsRequestCurrent(
                        videoId,
                        generation,
                        youtubeEngagementGeneration.get(),
                        state
                    )
                ) return@update state
                val currentComments = state.youtubeEngagement.comments
                val updated = when (result) {
                    is YoutubeCommentsResult.Available -> {
                        rememberYoutubeCommentContinuation(token)
                        val combined = (currentComments.items + result.page.items)
                            .distinctBy(YoutubeComment::id)
                        val merged = if (result.page.liveChat) {
                            combined.takeLast(MAX_LIVE_CHAT_ITEMS)
                        } else {
                            combined
                        }
                        val nextToken = nextYoutubeCommentsToken(
                            requestedToken = token,
                            candidateToken = result.page.nextToken,
                            successfulTokens = youtubeCommentContinuationHistory
                        )
                        currentComments.copy(
                            loaded = true,
                            loadingMore = false,
                            items = merged,
                            nextToken = nextToken,
                            nextPageUrl = result.page.nextPageUrl,
                            nextPollDelayMs = result.page.nextPollDelayMs,
                            liveChat = result.page.liveChat,
                            error = null
                        )
                    }
                    YoutubeCommentsResult.Disabled -> currentComments.copy(
                        loadingMore = false,
                        disabled = true,
                        nextToken = ""
                    )
                    is YoutubeCommentsResult.Failed -> currentComments.copy(
                        loadingMore = false,
                        error = "unavailable"
                    )
                }
                state.copy(
                    youtubeEngagement = state.youtubeEngagement.copy(comments = updated)
                )
            }
        }
    }

    fun toggleYoutubeCommentReplies(commentId: String) {
        val engagement = _state.value.youtubeEngagement
        val comment = engagement.comments.items.firstOrNull { it.id == commentId } ?: return
        if (comment.repliesExpanded) {
            updateYoutubeComment(commentId) { it.copy(repliesExpanded = false) }
            return
        }
        if (comment.replies.isNotEmpty()) {
            updateYoutubeComment(commentId) { it.copy(repliesExpanded = true) }
            return
        }
        loadYoutubeCommentReplies(commentId, append = false)
    }

    fun loadMoreYoutubeCommentReplies(commentId: String) {
        loadYoutubeCommentReplies(commentId, append = true)
    }

    private fun loadYoutubeCommentReplies(commentId: String, append: Boolean) {
        val engagement = _state.value.youtubeEngagement
        val comment = engagement.comments.items.firstOrNull { it.id == commentId } ?: return
        val token = if (append) comment.repliesNextToken else comment.replyToken
        if (engagement.videoId.isBlank() || token.isBlank() || comment.repliesLoading) return
        val videoId = engagement.videoId
        val generation = youtubeEngagementGeneration.get()
        youtubeCommentReplyJobs.remove(commentId)?.cancel()
        updateYoutubeComment(commentId) {
            it.copy(repliesExpanded = true, repliesLoading = true, repliesError = null)
        }
        val job = viewModelScope.launch {
            val result = youtubeCommentsRepository.replies(
                videoId = videoId,
                continuationToken = token,
                forceRefresh = comment.repliesError != null
            )
            if (!isActive || !isYoutubeCommentsRequestCurrent(videoId, generation)) return@launch
            when (result) {
                is YoutubeCommentsResult.Available -> updateYoutubeComment(commentId) { current ->
                    val base = if (append) current.replies else emptyList()
                    current.copy(
                        replies = (base + result.page.items).distinctBy(YoutubeComment::id),
                        repliesNextToken = result.page.nextToken.takeUnless { it == token }.orEmpty(),
                        repliesExpanded = true,
                        repliesLoading = false,
                        repliesError = null
                    )
                }
                YoutubeCommentsResult.Disabled -> updateYoutubeComment(commentId) {
                    it.copy(repliesLoading = false, repliesNextToken = "")
                }
                is YoutubeCommentsResult.Failed -> updateYoutubeComment(commentId) {
                    it.copy(repliesLoading = false, repliesError = "unavailable")
                }
            }
        }
        youtubeCommentReplyJobs[commentId] = job
        job.invokeOnCompletion { youtubeCommentReplyJobs.remove(commentId, job) }
    }

    private fun updateYoutubeComment(
        commentId: String,
        transform: (YoutubeComment) -> YoutubeComment
    ) {
        _state.update { state ->
            val comments = state.youtubeEngagement.comments
            val updatedItems = comments.items.map { comment ->
                if (comment.id == commentId) transform(comment) else comment
            }
            state.copy(
                youtubeEngagement = state.youtubeEngagement.copy(
                    comments = comments.copy(items = updatedItems)
                )
            )
        }
    }

    private fun fetchSponsorSegments(track: Track) {
        sponsorJob?.cancel()
        sponsorSegments = emptyList()
        sponsorSkipTracker.reset()
        if (
            !_state.value.sponsorBlockEnabled ||
            isLocalPlaybackTrack(track) ||
            track.id.isBlank() ||
            track.id.startsWith("chart-")
        ) return
        sponsorSkipTracker.beginPlayback(track.id)
        val ticket = playbackGeneration.current()
        sponsorJob = viewModelScope.launch {
            val result = try {
                sponsorBlockRepository.segments(track.id)
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                emptyList()
            }
            if (playbackGeneration.isCurrent(ticket) && _state.value.currentTrack?.id == track.id) sponsorSegments = result
        }
    }

    fun setSponsorBlock(value: Boolean) {
        preferences.setSponsorBlock(value)
        _state.update { it.copy(sponsorBlockEnabled = value) }
        if (!value) {
            sponsorJob?.cancel()
            sponsorSegments = emptyList()
            sponsorSkipTracker.reset()
        } else {
            _state.value.currentTrack?.let { fetchSponsorSegments(it) }
        }
    }

    fun setSkipSilence(value: Boolean) {
        preferences.setSkipSilence(value)
        player.setSkipSilence(value)
        _state.update { it.copy(skipSilence = value) }
    }

    fun openQueue() {
        _state.update { it.copy(showQueue = true) }
    }

    fun closeQueue() {
        queuePlaylistExportJob?.cancel()
        queuePlaylistExportJob = null
        queuePlaylistExportGeneration += 1L
        _state.update {
            it.copy(
                showQueue = false,
                queuePlaylistLoadingSpaceId = null,
                queuePlaylistDraft = null
            )
        }
    }

    fun openLyrics() {
        _state.update { it.copy(showLyrics = true) }
        val snapshot = _state.value
        val track = snapshot.currentTrack
        if (track != null && snapshot.lyrics.isEmpty() && !snapshot.lyricsLoading) {
            fetchLyrics(track)
        }
    }

    fun closeLyrics() {
        lyricsVersionsJob?.cancel()
        lyricsVersionsGeneration++
        _state.update { it.copy(showLyrics = false) }
    }

    fun loadLyricsVersions() {
        val track = _state.value.currentTrack ?: return
        lyricsVersionsJob?.cancel()
        val generation = ++lyricsVersionsGeneration
        val trackIdentity = playbackIdentity(track)
        _state.update { it.copy(lyricsVersionsLoading = true) }
        lyricsVersionsJob = viewModelScope.launch {
            try {
                val versions = lyricsRepository.versions(
                    title = track.title,
                    artist = track.artist,
                    durationSec = track.durationMs / 1_000L,
                    album = track.album,
                    videoId = youtubePlayableTrack(track)?.id.orEmpty(),
                    languageCode = _state.value.languageCode,
                    translate = _state.value.lyricsTranslationEnabled
                )
                val currentIdentity = _state.value.currentTrack?.let(::playbackIdentity)
                if (generation != lyricsVersionsGeneration || currentIdentity != trackIdentity) return@launch
                _state.update {
                    it.copy(
                        lyricsVersions = versions,
                        lyricsVersionsLoading = false,
                        lyricsManualSelection = versions.any { version -> version.selected }
                    )
                }
            } finally {
                val currentIdentity = _state.value.currentTrack?.let(::playbackIdentity)
                if (generation == lyricsVersionsGeneration && currentIdentity == trackIdentity) {
                    _state.update { it.copy(lyricsVersionsLoading = false) }
                }
            }
        }
    }

    fun selectLyricsVersion(version: LyricsRepository.LyricsVersion) {
        val track = _state.value.currentTrack ?: return
        lyricsVersionsJob?.cancel()
        val generation = ++lyricsVersionsGeneration
        val trackIdentity = playbackIdentity(track)
        lyricsVersionsJob = viewModelScope.launch {
            val result = lyricsRepository.selectVersion(
                title = track.title,
                artist = track.artist,
                durationSec = track.durationMs / 1_000L,
                album = track.album,
                videoId = youtubePlayableTrack(track)?.id.orEmpty(),
                languageCode = _state.value.languageCode,
                translate = _state.value.lyricsTranslationEnabled,
                version = version
            ) ?: return@launch
            val currentIdentity = _state.value.currentTrack?.let(::playbackIdentity)
            if (generation != lyricsVersionsGeneration || currentIdentity != trackIdentity) return@launch
            lyricsTrackId = trackIdentity
            val activeLine = lyricsEngine.currentLine(player.positionMs.coerceAtLeast(0L), result.lines)
            _state.update {
                it.copy(
                    lyrics = result.lines,
                    lyricsSections = result.sections,
                    lyricsSynced = result.synced,
                    lyricsProvider = result.provider,
                    lyricsTranslationState = result.translationState,
                    lyricsConfidence = result.confidence,
                    lyricsCached = result.cached,
                    lyricsManualSelection = true,
                    activeLyric = activeLine,
                    lyricsVersions = it.lyricsVersions.map { candidate ->
                        candidate.copy(selected = candidate.id == version.id)
                    }
                )
            }
            PlaybackService.publishSystemLyrics(
                track = track,
                lines = result.lines,
                synced = result.synced,
                provider = result.provider
            )
            val intelligence = withContext(Dispatchers.Default) { localIntelligence.analyze(track, result.lines) }
            if (generation == lyricsVersionsGeneration && _state.value.currentTrack?.let(::playbackIdentity) == trackIdentity) {
                _state.update { it.copy(intelligenceSummary = intelligence) }
            }
        }
    }

    fun useAutomaticLyrics() {
        val track = _state.value.currentTrack ?: return
        lyricsVersionsJob?.cancel()
        val generation = ++lyricsVersionsGeneration
        val trackIdentity = playbackIdentity(track)
        lyricsVersionsJob = viewModelScope.launch {
            lyricsRepository.useAutomatic(
                title = track.title,
                artist = track.artist,
                durationSec = track.durationMs / 1_000L,
                album = track.album,
                videoId = youtubePlayableTrack(track)?.id.orEmpty(),
                languageCode = _state.value.languageCode,
                translate = _state.value.lyricsTranslationEnabled
            )
            if (generation != lyricsVersionsGeneration || _state.value.currentTrack?.let(::playbackIdentity) != trackIdentity) return@launch
            _state.update { it.copy(lyricsManualSelection = false, lyricsVersions = emptyList()) }
            fetchLyrics(track)
        }
    }

    private fun fetchLyrics(track: Track) {
        lyricsJob?.cancel()
        val requestGeneration = ++lyricsRequestGeneration
        val ticket = playbackGeneration.current()
        val trackIdentity = playbackIdentity(track)
        val preserveVisibleLyrics = lyricsTrackId == trackIdentity && _state.value.lyrics.isNotEmpty()
        _state.update {
            it.copy(
                lyrics = if (preserveVisibleLyrics) it.lyrics else emptyList(),
                lyricsSections = if (preserveVisibleLyrics) it.lyricsSections else emptyList(),
                lyricsSynced = if (preserveVisibleLyrics) it.lyricsSynced else false,
                lyricsProvider = if (preserveVisibleLyrics) it.lyricsProvider else "",
                lyricsTranslationState = if (preserveVisibleLyrics) {
                    it.lyricsTranslationState
                } else {
                    LyricsTranslationState.DISABLED
                },
                lyricsConfidence = if (preserveVisibleLyrics) it.lyricsConfidence else 0,
                lyricsCached = if (preserveVisibleLyrics) it.lyricsCached else false,
                lyricsVersions = emptyList(),
                lyricsVersionsLoading = false,
                lyricsManualSelection = if (preserveVisibleLyrics) it.lyricsManualSelection else false,
                activeLyric = if (preserveVisibleLyrics) it.activeLyric else null,
                lyricsLoading = true,
                intelligenceSummary = if (preserveVisibleLyrics) it.intelligenceSummary else com.yasuda.derbis.domain.DerbisIntelligenceSummary()
            )
        }
        lyricsJob = viewModelScope.launch {
            var received = false
            try {
                lyricsRepository.observe(
                    title = track.title,
                    artist = track.artist,
                    durationSec = track.durationMs / 1000L,
                    album = track.album,
                    videoId = youtubePlayableTrack(track)?.id.orEmpty(),
                    languageCode = _state.value.languageCode,
                    translate = _state.value.lyricsTranslationEnabled
                ).collect { result ->
                    val currentIdentity = _state.value.currentTrack?.let(::playbackIdentity)
                    if (!playbackGeneration.isCurrent(ticket) || !isCurrentLyricsRequest(requestGeneration, lyricsRequestGeneration, trackIdentity, currentIdentity)) {
                        return@collect
                    }
                    received = true
                    lyricsTrackId = trackIdentity
                    val lines = result.lines
                    val activeLine = lyricsEngine.currentLine(player.positionMs.coerceAtLeast(0L), lines)
                    _state.update {
                        it.copy(
                            lyrics = lines,
                            lyricsSections = result.sections,
                            lyricsSynced = result.synced,
                            lyricsProvider = result.provider,
                            lyricsTranslationState = result.translationState,
                            lyricsConfidence = result.confidence,
                            lyricsCached = result.cached,
                            lyricsManualSelection = result.manualSelection,
                            activeLyric = activeLine,
                            lyricsLoading = false
                        )
                    }
                    PlaybackService.publishSystemLyrics(
                        track = track,
                        lines = lines,
                        synced = result.synced,
                        provider = result.provider
                    )
                    val intelligence = withContext(Dispatchers.Default) { localIntelligence.analyze(track, lines) }
                    val latestIdentity = _state.value.currentTrack?.let(::playbackIdentity)
                    if (playbackGeneration.isCurrent(ticket) && isCurrentLyricsRequest(requestGeneration, lyricsRequestGeneration, trackIdentity, latestIdentity)) {
                        _state.update { it.copy(intelligenceSummary = intelligence) }
                    }
                }
            } finally {
                val currentIdentity = _state.value.currentTrack?.let(::playbackIdentity)
                if (isCurrentLyricsRequest(requestGeneration, lyricsRequestGeneration, trackIdentity, currentIdentity)) {
                    _state.update { it.copy(lyricsLoading = false) }
                    if (!received && _state.value.lyrics.isEmpty()) {
                        val intelligence = withContext(Dispatchers.Default) { localIntelligence.analyze(track, emptyList()) }
                        val latestIdentity = _state.value.currentTrack?.let(::playbackIdentity)
                        if (isCurrentLyricsRequest(requestGeneration, lyricsRequestGeneration, trackIdentity, latestIdentity)) {
                            _state.update { it.copy(intelligenceSummary = intelligence) }
                        }
                    }
                }
            }
        }
    }

    private fun refreshQueuePrefetch() {
        prefetchJob?.cancel()
        PlaybackService.clearPreparedQueueNextIfStale()
        val current = _state.value.currentTrack
        if (current != null && !isLocalPlaybackTrack(current)) prefetchLyricsAround(current)
        if (current != null && !isLocalPlaybackTrack(current) && !_state.value.isVideoMode) prefetchNextMotionArtwork(current)
        if (
            _state.value.isPlaying &&
            current != null &&
            current.streamUrl.isNotBlank() &&
            !isLocalPlaybackTrack(current)
        ) {
            prefetchAround(current)
        } else {
            cancelAdvancedQueuePrefetch()
        }
    }

    private fun canRefreshCurrentMotionArtwork(
        snapshot: DerbisUiState,
        current: Track
    ): Boolean {
        if (!snapshot.animationsEnabled || !snapshot.motionArtworkEnabled || snapshot.interfaceSettings.dataSaverEnabled || snapshot.isVideoMode) {
            return false
        }
        return !current.isLiveRadio() && !isLocalPlaybackTrack(current)
    }

    private fun canPublishMotionArtworkForRequest(
        state: DerbisUiState,
        ticket: PlaybackTicket,
        expectedKey: String,
        requestToken: Long
    ): Boolean {
        val visualStateAllowsMotion =
            state.animationsEnabled && state.motionArtworkEnabled && !state.interfaceSettings.dataSaverEnabled && !state.isVideoMode
        val requestMatches =
            motionArtworkRequestToken.get() == requestToken && playbackGeneration.isCurrent(ticket)
        val identityMatches = state.currentTrack
            ?.let { activeTrack -> MotionArtworkIdentityKey.create(activeTrack) == expectedKey }
            ?: false
        return visualStateAllowsMotion && requestMatches && identityMatches
    }

    fun refreshCurrentMotionArtwork() {
        val snapshot = _state.value
        val current = snapshot.currentTrack ?: return
        if (!canRefreshCurrentMotionArtwork(snapshot, current)) return

        val expectedKey = MotionArtworkIdentityKey.create(current)
        val ticket = playbackGeneration.current()
        val source = snapshot.interfaceSettings.canvasSource
        val cachedIdentityKey = snapshot.motionArtwork?.identityKey
        motionArtworkJob?.cancel()
        motionArtworkPrefetchJob?.cancel()
        motionArtworkRequestToken.incrementAndGet()
        motionArtworkRequestKey = null
        _state.update { state ->
            val activeTrack = state.currentTrack
            if (
                activeTrack != null &&
                playbackGeneration.isCurrent(ticket) &&
                MotionArtworkIdentityKey.create(activeTrack) == expectedKey
            ) {
                state.copy(motionArtwork = null, motionArtworkLoading = true)
            } else {
                state
            }
        }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    motionArtworkEngine.invalidate(
                        track = current,
                        source = source,
                        cachedIdentityKey = cachedIdentityKey
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                Timber.d(error, "Motion artwork selective refresh invalidation failed for %s", current.id)
            }

            if (!isActive || !playbackGeneration.isCurrent(ticket)) return@launch
            val activeTrack = _state.value.currentTrack ?: return@launch
            if (
                _state.value.isVideoMode ||
                MotionArtworkIdentityKey.create(activeTrack) != expectedKey
            ) {
                return@launch
            }
            refreshMotionArtworkAround(activeTrack)
        }
    }

    private fun refreshMotionArtworkAround(current: Track) {
        if (
            !_state.value.animationsEnabled ||
            !_state.value.motionArtworkEnabled ||
            _state.value.interfaceSettings.dataSaverEnabled ||
            _state.value.isVideoMode ||
            current.isPersonalCollectionTrack()
        ) {
            motionArtworkJob?.cancel()
            motionArtworkPrefetchJob?.cancel()
            motionArtworkRequestToken.incrementAndGet()
            motionArtworkRequestKey = null
            _state.update { it.copy(motionArtwork = null, motionArtworkLoading = false) }
            return
        }
        val expectedKey = MotionArtworkIdentityKey.create(current)
        val ticket = playbackGeneration.current()
        val previousGeneration = motionArtworkRequestGeneration
        if (
            _state.value.motionArtwork != null &&
            previousGeneration != ticket.generation
        ) {
            _state.update { state ->
                state.copy(motionArtwork = null, motionArtworkLoading = true)
            }
        }
        if (
            motionArtworkJob?.isActive == true &&
            motionArtworkRequestKey == expectedKey &&
            motionArtworkRequestGeneration == ticket.generation
        ) {
            return
        }
        val requestToken = motionArtworkRequestToken.incrementAndGet()
        motionArtworkJob?.cancel()
        motionArtworkRequestKey = expectedKey
        motionArtworkRequestGeneration = ticket.generation
        launchMotionArtworkResolution(current, expectedKey, ticket, requestToken)
    }

    private fun publishMotionArtworkForRequest(
        artwork: MotionArtwork?,
        ticket: PlaybackTicket,
        expectedKey: String,
        requestToken: Long
    ) {
        _state.update { current ->
            if (canPublishMotionArtworkForRequest(current, ticket, expectedKey, requestToken)) {
                current.copy(
                    motionArtwork = artwork,
                    motionArtworkLoading = false
                )
            } else {
                current
            }
        }
    }

    private fun launchMotionArtworkResolution(
        current: Track,
        expectedKey: String,
        ticket: PlaybackTicket,
        requestToken: Long
    ) {
        motionArtworkJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                var stabilized: MotionArtwork? = null
                runCatching {
                    motionArtworkEngine
                        .resolveProgressive(current, _state.value.interfaceSettings.canvasSource)
                        .collect { artwork ->
                            stabilized = artwork
                            publishMotionArtworkForRequest(artwork, ticket, expectedKey, requestToken)
                        }
                }
                    .onFailure { error ->
                        if (error is CancellationException) throw error
                        Timber.d(error, "Motion artwork resolve failed for %s", current.id)
                    }
                if (!isActive) return@launch
                publishMotionArtworkForRequest(stabilized, ticket, expectedKey, requestToken)
                scheduleMotionArtworkSessionRetry(expectedKey, ticket, requestToken, stabilized)
                prefetchNextMotionArtwork(current)
            } finally {
                if (
                    motionArtworkRequestToken.get() == requestToken &&
                    motionArtworkRequestKey == expectedKey
                ) {
                    motionArtworkRequestKey = null
                }
            }
        }
    }

    /**
     * A cold start can mint the Spotify token a few seconds after the first resolve gives up
     * (or while it is still waiting), which otherwise leaves Canvas blank until the listener
     * changes track or opens the Spotify sheet's Test button. When a resolution comes up empty,
     * schedule one bounded follow-up for the same track so the canvas appears on its own.
     * Bounded per track identity; any newer resolution cancels the pending retry.
     */
    private fun scheduleMotionArtworkSessionRetry(
        expectedKey: String,
        ticket: PlaybackTicket,
        requestToken: Long,
        published: MotionArtwork?
    ) {
        if (motionArtworkSessionRetryKey != expectedKey) {
            motionArtworkSessionRetryKey = expectedKey
            motionArtworkSessionRetryAttempts = 0
        }
        if (published != null) return
        if (!DerbisSpotifySession.hasSession()) return
        if (!_state.value.motionArtworkEnabled || !_state.value.animationsEnabled) return
        if (_state.value.isVideoMode) return
        if (motionArtworkSessionRetryAttempts >= MOTION_ARTWORK_SESSION_RETRY_MAX_ATTEMPTS) return
        motionArtworkSessionRetryAttempts += 1
        viewModelScope.launch {
            delay(MOTION_ARTWORK_SESSION_RETRY_DELAY_MS)
            if (!isActive) return@launch
            if (motionArtworkRequestToken.get() != requestToken) return@launch
            if (!playbackGeneration.isCurrent(ticket)) return@launch
            val current = _state.value
            val still = current.currentTrack ?: return@launch
            if (current.isVideoMode || current.motionArtwork != null) return@launch
            if (!current.motionArtworkEnabled || !current.animationsEnabled) return@launch
            if (MotionArtworkIdentityKey.create(still) != expectedKey) return@launch
            Timber.d("motion artwork retry attempt=%d title=%s", motionArtworkSessionRetryAttempts, still.title)
            refreshMotionArtworkAround(still)
        }
    }

    private fun prefetchNextMotionArtwork(current: Track) {
        motionArtworkPrefetchJob?.cancel()
        if (!_state.value.animationsEnabled || !_state.value.motionArtworkEnabled ||
            _state.value.interfaceSettings.dataSaverEnabled || _state.value.isVideoMode
        ) return
        val generation = queueEngine.state.value.generation
        val currentKey = MotionArtworkIdentityKey.create(current)
        val next = queueEngine.upcoming(2)
            .firstOrNull { !samePlayableTrack(it, current) && !it.isPersonalCollectionTrack() }
            ?: return
        val nextKey = MotionArtworkIdentityKey.create(next)
        val prefetchToken = ++motionArtworkPrefetchToken
        motionArtworkPrefetchKey = nextKey
        motionArtworkPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                delay(180L)
                if (!isActive || _state.value.isVideoMode) return@launch
                val active = _state.value.currentTrack ?: return@launch
                if (
                    !shouldContinueMotionPrefetch(
                        activeKey = MotionArtworkIdentityKey.create(active),
                        currentKey = currentKey,
                        nextKey = nextKey,
                        queueChanged = queueEngine.state.value.generation != generation
                    )
                ) {
                    return@launch
                }
                runCatching {
                    motionArtworkEngine.prefetchNext(next, _state.value.interfaceSettings.canvasSource)
                }
                    .onFailure { error ->
                        if (error is CancellationException) throw error
                        Timber.d(error, "Motion artwork prefetch failed for %s", next.id)
                    }
            } finally {
                if (motionArtworkPrefetchToken == prefetchToken) motionArtworkPrefetchKey = null
            }
        }
    }

    private fun cancelPageMotion() {
        artistMotionJob?.cancel()
        albumMotionJob?.cancel()
    }

    private fun refreshPageMotionArtwork() {
        val state = _state.value
        if (state.showArtist) state.artistProfile?.let(::refreshArtistMotionArtwork)
        if (state.showAlbum) state.albumDetail?.let(::refreshAlbumMotionArtwork)
    }

    private fun refreshArtistMotionArtwork(profile: ArtistProfile, keepCurrent: Boolean = false) {
        val seeds = selectArtistMotionSeeds(
            profileName = profile.name,
            tracks = profile.topSongs,
            isLocal = ::isLocalPlaybackTrack
        )
        val request = ArtistMotionRequest(artistMotionIdentity(profile), seeds.map(::playbackIdentity))
        if (keepCurrent && request.identity == artistMotionRequest?.identity) {
            val published = _state.value.artistMotionArtwork != null && artistMotionPublished
            val sameWorkInFlight = artistMotionJob?.isActive == true && request == artistMotionRequest
            if (published || sameWorkInFlight) return
        }
        artistMotionJob?.cancel()
        artistMotionRequest = request
        artistMotionPublished = false
        if (!_state.value.animationsEnabled || !_state.value.motionArtworkEnabled || _state.value.interfaceSettings.dataSaverEnabled) {
            _state.update { it.copy(artistMotionArtwork = null) }
            return
        }
        if (profile.name.isBlank() && seeds.isEmpty()) {
            _state.update { it.copy(artistMotionArtwork = null) }
            return
        }
        artistMotionJob = viewModelScope.launch(Dispatchers.IO) {
            val attempts = buildList<suspend () -> MotionArtwork?> {
                seeds.forEach { track ->
                    add {
                        runCatchingPreservingCancellation {
                            motionArtworkEngine.resolve(track, DerbisCanvasSource.Auto)
                        }.onFailure { error ->
                            Timber.d(error, "Artist motion artwork resolve failed for %s", profile.name)
                        }.getOrNull()
                    }
                }
            }
            val resolved = firstAvailableMotionArtwork(attempts)
            Timber.d(
                "Artist hero motion %s artist=%s provider=%s",
                if (resolved == null) "NONE" else "ASSIGNED",
                profile.name,
                resolved?.provider.orEmpty()
            )
            if (!isActive) return@launch
            val visible = _state.value.artistProfile ?: return@launch
            if (!_state.value.showArtist || !sameArtistProfile(visible, profile)) return@launch
            withContext(Dispatchers.Main) {
                if (artistMotionRequest != request) return@withContext
                artistMotionPublished = resolved != null
                _state.update { it.copy(artistMotionArtwork = resolved) }
            }
        }
    }

    private data class ArtistMotionRequest(
        val identity: String,
        val seedIdentities: List<String>
    )

    private fun artistMotionIdentity(profile: ArtistProfile): String =
        profile.browseId.trim().lowercase(Locale.ROOT).ifBlank { profile.name.trim().lowercase(Locale.ROOT) }

    private fun refreshAlbumMotionArtwork(detail: AlbumDetail) {
        albumMotionJob?.cancel()
        if (!_state.value.animationsEnabled || !_state.value.motionArtworkEnabled || _state.value.interfaceSettings.dataSaverEnabled) {
            _state.update { it.copy(albumMotionArtwork = null) }
            return
        }
        val seed = selectAlbumMotionSeed(detail, ::isLocalPlaybackTrack)
        if (seed == null) {
            _state.update { it.copy(albumMotionArtwork = null) }
            return
        }
        albumMotionJob = viewModelScope.launch(Dispatchers.IO) {
            val publishForVisibleAlbum: (MotionArtwork?) -> Unit = { artwork ->
                _state.update { current ->
                    if (
                        canPublishAlbumMotionArtwork(
                            visible = current.albumDetail,
                            expected = detail,
                            albumVisible = current.showAlbum,
                            animationsEnabled = current.animationsEnabled,
                            motionArtworkEnabled = current.motionArtworkEnabled
                        )
                    ) {
                        current.copy(albumMotionArtwork = artwork)
                    } else {
                        current
                    }
                }
            }
            var published = false
            runCatching {
                motionArtworkEngine
                    .resolveProgressive(seed, DerbisCanvasSource.Auto)
                    .collect { artwork ->
                        published = true
                        publishForVisibleAlbum(artwork)
                    }
            }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    Timber.d(error, "Album motion artwork resolve failed for %s", seed.album)
                }
            if (!isActive) return@launch
            if (!published) publishForVisibleAlbum(null)
        }
    }

    private fun prefetchLyricsAround(current: Track) {
        lyricsPrefetchJob?.cancel()
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        val generation = queueEngine.state.value.generation
        val plan = adaptivePlaybackPolicy.current(videoMode = false)
        val networkProfile = lyricsNetworkProfile()
        if (!networkProfile.connected) return
        val unmetered = networkProfile.unmetered
        val limit = when {
            plan.powerConstrained || plan.lowRam -> 1
            unmetered -> 2
            else -> 1
        }
        val upcoming = queueEngine.upcoming(limit + 1)
            .filterNot { samePlayableTrack(it, current) }
            .distinctBy { playbackIdentity(it) }
            .take(limit)
        if (upcoming.isEmpty()) return
        val languageCode = _state.value.languageCode
        val translate = _state.value.lyricsTranslationEnabled
        lyricsPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            delay(if (plan.powerConstrained) 1_500L else 550L)
            upcoming.forEachIndexed { index, track ->
                if (!isActive || queueEngine.state.value.generation != generation) return@launch
                if (index > 0) delay(if (unmetered) 650L else 1_200L)
                runCatching {
                    lyricsRepository.prefetch(
                        title = track.title,
                        artist = track.artist,
                        durationSec = track.durationMs / 1_000L,
                        album = track.album,
                        videoId = youtubePlayableTrack(track)?.id.orEmpty(),
                        languageCode = languageCode,
                        translate = translate
                    )
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    Timber.d(error, "Lyrics prefetch failed for %s", track.id)
                }
            }
        }
    }

    private fun lyricsNetworkProfile(): LyricsNetworkProfile {
        val connectivity = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
            ?: return LyricsNetworkProfile(false, false)
        val network = connectivity.activeNetwork ?: return LyricsNetworkProfile(false, false)
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return LyricsNetworkProfile(false, false)
        val connected = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val unmetered = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val backgroundRestricted = !unmetered &&
            connectivity.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
        return LyricsNetworkProfile(connected && !backgroundRestricted, unmetered)
    }


    private data class LyricsNetworkProfile(
        val connected: Boolean,
        val unmetered: Boolean
    )

    private fun prefetchAround(playable: Track) {
        prefetchNextTracks(playable)
        syncAdvancedQueuePrefetch()
    }

    private fun prefetchNextTracks(playable: Track) {
        prefetchJob?.cancel()
        PlaybackService.clearPreparedQueueNextIfStale()
        if (isLocalPlaybackTrack(playable)) return
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
            ensureRadioTail(force = false)
            return
        }
        // Keep bandwidth-heavy prefetch governed by the lyrics/data-saver policy, but still let
        // the explicitly enabled Endless queue request its small foreground recommendation page.
        if (!lyricsNetworkProfile().connected) {
            ensureRadioTail(force = false)
            return
        }
        if (!queuePrefetchAllowed(_state.value.audioSettings)) {
            ensureRadioTail(force = false)
            return
        }
        val queueSnapshot = queueEngine.state.value
        val repeatsSingleTrack = queueSnapshot.repeatMode == RepeatMode.One
        val generation = queueSnapshot.generation
        prefetchJob = viewModelScope.launch(Dispatchers.IO) {
            val plan = adaptivePlaybackPolicy.current(_state.value.isVideoMode)
            val upcoming = if (repeatsSingleTrack) emptyList() else queueEngine.upcoming(plan.resolveCount)
            val candidates = upcoming
                .filterNot { samePlayableTrack(it, playable) }
                .distinctBy { playbackIdentity(it) }
            if (candidates.isEmpty()) {
                ensureRadioTail(force = false)
                return@launch
            }
            val semaphore = Semaphore(plan.concurrency.coerceAtLeast(1))
            coroutineScope {
                candidates.forEachIndexed { index, track ->
                    launch {
                        if (index > 0) delay(index * plan.staggerMs)
                        semaphore.withPermit {
                            if (!isActive || queueEngine.state.value.generation != generation) return@withPermit
                            val resolved = resolveQueuePrefetchTrack(track, _state.value.isVideoMode)
                            if (resolved != null && index < plan.primeCount && queueEngine.state.value.generation == generation) {
                                if (_state.value.isVideoMode) {
                                    runCatchingPreservingCancellation { playbackWarmup.primeVideo(resolved) }
                                } else {
                                    val tierBytes = queuePrefetchPrimeBytes(index, plan.primeBytes)
                                    if (tierBytes > 0L) {
                                        runCatchingPreservingCancellation {
                                            playbackWarmup.prime(resolved, tierBytes)
                                        }
                                    }
                                    if (index == 0 && !plan.lowRam && !plan.powerConstrained) {
                                        PlaybackService.prepareQueueNext(resolved)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ensureRadioTail(force = false)
        }
    }

    private suspend fun resolveQueuePrefetchTrack(track: Track, videoMode: Boolean): Track? {
        val youtube = youtubePlayableTrack(track)
        return if (youtube != null) {
            resolver.prefetch(youtube, videoMode)
        } else {
            val match = runCatchingPreservingCancellation {
                repository.searchSongMatch(track.title, track.artist, _state.value.languageCode)
            }.getOrNull()
            match?.let { resolver.prefetch(it, videoMode) }
        }
    }

    private data class AdvancedPrefetchKey(
        val generation: Long,
        val identity: String,
        val windowSize: Int,
        val shuffleEnabled: Boolean,
        val mobileDataAllowed: Boolean
    )

    private fun syncAdvancedQueuePrefetch() {
        val snapshot = _state.value
        if (dataSaverBlocksBackgroundNetwork(snapshot.interfaceSettings)) {
            cancelAdvancedQueuePrefetch()
            return
        }
        val windowSize = snapshot.audioSettings.advancedQueuePrefetchTracks
        if (windowSize <= 0) {
            cancelAdvancedQueuePrefetch()
            return
        }
        val current = snapshot.currentTrack
        val queueSnapshot = queueEngine.state.value
        if (
            current == null ||
            snapshot.isVideoMode ||
            current.streamUrl.isBlank() ||
            current.isLiveRadio() ||
            isLocalPlaybackTrack(current) ||
            queueSnapshot.repeatMode == RepeatMode.One
        ) {
            cancelAdvancedQueuePrefetch()
            return
        }
        val key = AdvancedPrefetchKey(
            generation = queueSnapshot.generation,
            identity = playbackIdentity(current),
            windowSize = windowSize,
            shuffleEnabled = queueSnapshot.shuffleEnabled,
            mobileDataAllowed = snapshot.audioSettings.advancedQueuePrefetchOnMobileData
        )
        if (advancedPrefetchJob?.isActive == true && advancedPrefetchKey == key) return
        advancedPrefetchJob?.cancel()
        advancedPrefetchKey = key
        val lightPrefetch = prefetchJob
        advancedPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            lightPrefetch?.join()
            delay(ADVANCED_PREFETCH_START_DELAY_MS)
            val windowFinished = CompletableDeferred<Unit>()
            coroutineScope {
                val networkWatch = launch {
                    advancedPrefetchNetworkSuitable(key.mobileDataAllowed).collectLatest { suitable ->
                        if (suitable) {
                            prefetchAdvancedWindow(current, key)
                            windowFinished.complete(Unit)
                        }
                    }
                }
                windowFinished.await()
                networkWatch.cancel()
            }
        }
    }

    private fun cancelAdvancedQueuePrefetch() {
        advancedPrefetchJob?.cancel()
        advancedPrefetchJob = null
        advancedPrefetchKey = null
    }

    private fun isAdvancedPrefetchCurrent(key: AdvancedPrefetchKey): Boolean {
        val snapshot = _state.value
        val current = snapshot.currentTrack ?: return false
        val queueSnapshot = queueEngine.state.value
        return queueSnapshot.generation == key.generation &&
            queueSnapshot.shuffleEnabled == key.shuffleEnabled &&
            playbackIdentity(current) == key.identity &&
            snapshot.audioSettings.advancedQueuePrefetchTracks == key.windowSize &&
            snapshot.audioSettings.advancedQueuePrefetchOnMobileData == key.mobileDataAllowed
    }

    private fun advancedPrefetchConditionsMet(windowSize: Int): Boolean {
        val plan = adaptivePlaybackPolicy.current(false)
        val network = lyricsNetworkProfile()
        return advancedPrefetchAllowed(
            AdvancedPrefetchConditions(
                windowSize = windowSize,
                videoMode = _state.value.isVideoMode,
                connected = network.connected,
                unmetered = network.unmetered,
                mobileDataAllowed = _state.value.audioSettings.advancedQueuePrefetchOnMobileData,
                lowRam = plan.lowRam,
                powerConstrained = plan.powerConstrained,
                freeDiskBytes = getApplication<Application>().cacheDir.usableSpace
            )
        )
    }

    private suspend fun prefetchAdvancedWindow(current: Track, key: AdvancedPrefetchKey) {
        DerbisMediaCache.get(getApplication())
        val budgetBytes = advancedPrefetchBudgetBytes(DerbisMediaCache.configuredMaxBytes())
        var usedBytes = 0L
        var completeTracks = 0
        var stopReason = "window"
        val candidates = queueEngine.upcoming(key.windowSize)
            .filterNot { samePlayableTrack(it, current) }
            .distinctBy { playbackIdentity(it) }
        for (track in candidates) {
            currentCoroutineContext().ensureActive()
            if (!isAdvancedPrefetchCurrent(key)) {
                stopReason = "stale"
                break
            }
            if (!advancedPrefetchConditionsMet(key.windowSize)) {
                stopReason = "conditions"
                break
            }
            val trackLimit = advancedPrefetchTrackLimit(usedBytes, budgetBytes)
            if (trackLimit <= 0L) {
                stopReason = "budget"
                break
            }
            if (isLocalPlaybackTrack(track) || track.isLiveRadio()) continue
            val resolved = resolveQueuePrefetchTrack(track, videoMode = false)
            if (resolved == null) {
                Timber.d("advanced prefetch unresolved id=%s", track.id)
                continue
            }
            if (!isAdvancedPrefetchCurrent(key)) {
                stopReason = "stale"
                break
            }
            val outcome = playbackWarmup.cacheCompletely(resolved, trackLimit) ?: continue
            usedBytes += outcome.cachedBytes.coerceAtLeast(0L)
            if (outcome.complete) completeTracks++
            delay(ADVANCED_PREFETCH_TRACK_GAP_MS)
        }
        Timber.d(
            "advanced prefetch window stop=%s complete=%d/%d used=%d budget=%d",
            stopReason,
            completeTracks,
            candidates.size,
            usedBytes,
            budgetBytes
        )
    }

    private fun advancedPrefetchNetworkSuitable(mobileDataAllowed: Boolean): Flow<Boolean> = callbackFlow {
        val connectivity = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val dataSaverOn = connectivity?.restrictBackgroundStatus ==
                    ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
                trySend(isAdvancedPrefetchNetwork(capabilities, mobileDataAllowed, dataSaverOn))
            }

            override fun onLost(network: Network) {
                trySend(false)
            }
        }
        val registered = connectivity != null && runCatching {
            connectivity.registerDefaultNetworkCallback(callback)
        }.isSuccess
        if (!registered) trySend(false)
        awaitClose {
            if (registered) runCatching { connectivity.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()

    private fun isAdvancedPrefetchNetwork(
        capabilities: NetworkCapabilities,
        mobileDataAllowed: Boolean,
        dataSaverOn: Boolean
    ): Boolean = advancedPrefetchNetworkAllowed(
        internet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
        validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        unmetered = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
        mobileDataAllowed = mobileDataAllowed,
        dataSaverOn = dataSaverOn
    )

    /**
     * One guarded append against a particular persistent radio session.  The session reference is
     * the fence: navigating into another queue or starting another song radio cannot append an
     * old provider page into the new listener queue.
     */
    private data class RadioTailRequest(
        val radioSeed: Track,
        val fallbackSeed: Track,
        val session: RadioSession,
        val targetUpcoming: Int,
        val minimumAdditions: Int
    )

    private data class RadioTailPage(
        val tracks: List<Track>,
        val radioId: String = "",
        val continuation: String = ""
    )

    private fun ensureRadioTail(
        force: Boolean,
        playWhenReady: Boolean = false,
        insertAfterCurrent: Boolean = false,
        targetUpcomingOverride: Int? = null,
        minimumAdditions: Int = 0
    ) {
        val request = radioTailRequest(force, targetUpcomingOverride, minimumAdditions) ?: return
        radioJob = viewModelScope.launch(Dispatchers.IO) {
            appendRadioTail(request, playWhenReady, insertAfterCurrent)
        }
    }

    private fun radioTailRequest(
        force: Boolean,
        targetUpcomingOverride: Int? = null,
        minimumAdditions: Int = 0
    ): RadioTailRequest? {
        val snapshot = queueEngine.state.value
        val anchor = snapshot.currentTrack ?: return null
        if (anchor.isLiveRadio()) return null
        if (!snapshot.radioEnabled) return null
        val targetUpcoming = targetUpcomingOverride
            ?.coerceAtLeast(radioTailTargetUpcoming(_state.value.audioSettings.advancedQueuePrefetchTracks))
            ?: radioTailTargetUpcoming(_state.value.audioSettings.advancedQueuePrefetchTracks)
        if (!force && queueEngine.upcoming(targetUpcoming).size >= targetUpcoming) return null
        if (radioJob?.isActive == true) return null
        // Endless Listening is an explicit foreground action. Unlike lyrics/background prefetch,
        // it must not silently disappear on a metered or Android Data Saver connection while the
        // listener can already stream the selected song.
        if (isLocalPlaybackTrack(anchor) || !hasInternetCapableNetwork()) return null
        val session = radioSession.get()?.takeIf { it.isActiveFor(snapshot) } ?: return null
        return RadioTailRequest(
            // The YouTube Music radio remains rooted at the resolved session seed. The currently
            // heard song is retained only for the safe, stateless fallback path.
            radioSeed = session.seed,
            fallbackSeed = anchor,
            session = session,
            targetUpcoming = targetUpcoming,
            minimumAdditions = minimumAdditions.coerceAtLeast(0)
        )
    }

    private suspend fun appendRadioTail(
        request: RadioTailRequest,
        playWhenReady: Boolean,
        insertAfterCurrent: Boolean = false
    ) {
        val targetUpcoming = request.targetUpcoming
        val tailFetchLimit = radioTailFetchLimit(targetUpcoming, queueEngine.upcoming(targetUpcoming).size)
        val fetchLimit = if (insertAfterCurrent) {
            maxOf(tailFetchLimit, RADIO_START_FETCH)
        } else {
            maxOf(tailFetchLimit, request.minimumAdditions)
        }
        val page = fetchRadioPage(request, fetchLimit)
        rememberRelatedCandidates(request.radioSeed, page.tracks)
        val current = currentRadioSnapshot(request) ?: return
        val mixedRadioTracks = mixRadioTracks(request, current, page, insertAfterCurrent)
        // The queue engine performs each append as one structural mutation. Advance the saved
        // continuation only after that mutation has accepted this page for the same session.
        appendMixedRadioTracks(mixedRadioTracks, targetUpcoming, insertAfterCurrent)
        updateRadioSession(request, page, mixedRadioTracks)
        continueAfterRadioAppend(mixedRadioTracks, playWhenReady)
    }

    private suspend fun fetchRadioPage(request: RadioTailRequest, fetchLimit: Int): RadioTailPage {
        val session = request.session
        val persistentPage = try {
            when {
                session.radioId.isNotBlank() && session.continuation.isNotBlank() -> {
                    repository.radioContinuationPage(
                        seed = request.radioSeed,
                        radioId = session.radioId,
                        continuation = session.continuation,
                        languageCode = _state.value.languageCode
                    )
                }
                session.radioId.isBlank() -> {
                    repository.radioPage(
                        seed = request.radioSeed,
                        languageCode = _state.value.languageCode
                    )
                }
                // A radio response with no next token has completed. Do not rebuild its first
                // page: let the existing, non-destructive fallback supply more listening instead.
                else -> null
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        persistentPage
            ?.takeIf { it.tracks.isNotEmpty() }
            ?.toRadioTailPage()
            ?.let { return it }

        // The old recommendation assembly remains a failure fallback only. It never clears the
        // listener's queue and it never overwrites a working RDAMVM continuation.
        val fallbackTracks = try {
            repository.radio(
                seed = request.fallbackSeed,
                languageCode = _state.value.languageCode,
                limit = fetchLimit,
                excludeIds = session.addedIds,
                diversify = true
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
        return RadioTailPage(tracks = fallbackTracks)
    }

    private fun YoutubeMusicRadioPage.toRadioTailPage(): RadioTailPage = RadioTailPage(
        tracks = tracks,
        radioId = radioId,
        continuation = continuation
    )

    private fun currentRadioSnapshot(request: RadioTailRequest): PlaybackQueueSnapshot? {
        val current = queueEngine.state.value
        return current.takeIf {
            it.radioEnabled &&
                request.session.isActiveFor(it) &&
                radioSession.get() === request.session
        }
    }

    private fun mixRadioTracks(
        request: RadioTailRequest,
        current: PlaybackQueueSnapshot,
        page: RadioTailPage,
        insertAfterCurrent: Boolean
    ): List<Track> {
        val radioTracks = _state.value.artistExclusions.filterTracks(page.tracks)
        val bonusScores = smartOrbitPool.bonusScores
        val orderedRadioTracks = smartRankingProfile(bonusScores)?.let { signals ->
            ListeningSignalRanker.rank(
                candidates = radioTracks,
                profile = signals,
                limit = radioTracks.size,
                bonusScores = bonusScores
            )
        } ?: radioTracks
        return RadioMixer.mix(
            candidates = orderedRadioTracks,
            seed = request.radioSeed,
            queued = current.tracks,
            recentContext = radioMixContext(current, insertAfterCurrent),
            recentlyPlayed = radioRecentlyPlayed(current),
            // Preserve every unique track in a real provider page before advancing its cursor.
            // The smaller caps only apply to the legacy fallback path.
            limit = if (page.radioId.isNotBlank()) radioTracks.size else if (insertAfterCurrent) {
                RADIO_START_TRACKS
            } else {
                RADIO_MIX_LIMIT
            }
        )
    }

    private fun appendMixedRadioTracks(
        tracks: List<Track>,
        targetUpcoming: Int,
        insertAfterCurrent: Boolean
    ) {
        if (tracks.isEmpty()) return
        if (insertAfterCurrent) {
            queueEngine.insertRadioTracksAfterCurrent(tracks, tracks.size.coerceAtLeast(1))
        } else {
            appendRadioTracksUntil(tracks, targetUpcoming)
        }
    }

    private fun updateRadioSession(
        request: RadioTailRequest,
        page: RadioTailPage,
        mixedRadioTracks: List<Track>
    ) {
        val session = request.session
        val queuedIds = queueEngine.state.value.tracks.mapTo(HashSet(), Track::id)
        val added = mixedRadioTracks.map(Track::id).filter { it in queuedIds && it !in session.addedIds }
        val updated = if (page.radioId.isNotBlank()) {
            // Preserve the provider cursor even if mixer filtering had nothing new to append;
            // otherwise the next tail request would repeat this same page forever.
            session.recordPage(page.radioId, page.continuation, added)
        } else {
            session.recordAdded(added)
        }
        if (updated != session) radioSession.compareAndSet(session, updated)
    }

    private suspend fun continueAfterRadioAppend(tracks: List<Track>, playWhenReady: Boolean) {
        if (tracks.isEmpty()) return
        if (!playWhenReady) {
            if (_state.value.audioSettings.advancedQueuePrefetchTracks > 0) {
                withContext(Dispatchers.Main) { syncAdvancedQueuePrefetch() }
            }
            return
        }
        withContext(Dispatchers.Main) {
            queueEngine.next(respectRepeatOne = false)?.let(::startResolve)
        }
    }

    private fun appendRadioTracksUntil(tracks: List<Track>, targetUpcoming: Int) {
        if (queueEngine.upcoming(targetUpcoming).size >= targetUpcoming) return
        // A provider page reaches the queue in one engine mutation, keeping player state and the
        // visible queue aligned before its continuation cursor is committed to RadioSession.
        queueEngine.appendRadioTracks(tracks, batchSize = tracks.size.coerceAtLeast(1))
    }

    private fun rankingSignalProfile(): com.yasuda.derbis.domain.ListeningSignalProfile? {
        val feedback = _state.value.recommendationFeedback
        val signals = listeningSignals
        val profile = when {
            signals == null && feedback.isEmpty -> return null
            signals == null -> com.yasuda.derbis.domain.ListeningSignalProfile(feedback = feedback)
            signals.feedback == feedback -> signals
            else -> signals.copy(feedback = feedback)
        }
        return profile.takeIf { it.hasSignal }
    }

    private fun smartRankingProfile(bonusScores: Map<String, Int>): ListeningSignalProfile? =
        rankingSignalProfile() ?: ListeningSignalProfile().takeIf { bonusScores.isNotEmpty() }

    private fun rememberRelatedCandidates(seed: Track, related: List<Track>) {
        if (related.isEmpty()) return
        val key = playbackIdentity(seed)
        val bounded = related.take(SmartOrbitEngine.RELATED_PER_SEED * 2)
        synchronized(relatedCandidateCache) {
            relatedCandidateCache[key] = bounded
            while (relatedCandidateCache.size > RELATED_CANDIDATE_CACHE_SEEDS) {
                relatedCandidateCache.remove(relatedCandidateCache.keys.first())
            }
        }
    }

    private fun cachedRelatedCandidates(seed: Track): List<Track>? =
        synchronized(relatedCandidateCache) { relatedCandidateCache[playbackIdentity(seed)] }

    private fun maybeRecordSignificantListen(durationMs: Long) {
        if (listenSessionSignificant) return
        val track = listenSessionTrack ?: return
        if (!ListenPlayPolicy.isSignificantProgress(listenSessionAccumulatedMs, durationMs)) return
        listenSessionSignificant = true
        if (track.isLiveRadio() || isLocalPlaybackTrack(track)) return
        val cached = cachedRelatedCandidates(track)
        val languageCode = _state.value.languageCode
        viewModelScope.launch(Dispatchers.IO) {
            val related = cached ?: if (lyricsNetworkProfile().connected) {
                runCatchingPreservingCancellation {
                    repository.radio(track, languageCode, SmartOrbitEngine.RELATED_PER_SEED)
                }.getOrNull().orEmpty()
            } else {
                emptyList()
            }
            if (related.isEmpty()) return@launch
            smartOrbitMutex.withLock { smartOrbitPool = smartOrbitStore.recordRelated(track, related) }
            withContext(Dispatchers.Main) { refreshSmartOrbit() }
        }
    }

    private fun refreshSmartOrbit() {
        smartOrbitRefreshJob?.cancel()
        smartOrbitRefreshJob = viewModelScope.launch(Dispatchers.Default) {
            smartOrbitRefreshMutex.withLock {
                val discoveries = computeSmartOrbitDiscoveries()
                val retireRestored = !smartOrbitApplied && !smartOrbitPool.isEmpty
                smartOrbitApplied = true
                if (discoveries == smartOrbitDiscoveries && !retireRestored) return@withLock
                smartOrbitDiscoveries = discoveries
                _state.update { current ->
                    current.copy(personalOrbitTracks = rankSmartOrbit(buildSmartOrbit(current), current.recommendationFeedback))
                }
            }
        }
    }

    private fun computeSmartOrbitDiscoveries(): List<Track> {
        val pool = smartOrbitPool
        if (pool.isEmpty) return emptyList()
        val snapshot = _state.value
        val rejected = queueEngine.rejectedAutomaticKeys()
        val profile = listeningSignals?.copy(feedback = snapshot.recommendationFeedback)
        val heardArtistsByTitle = HashMap<String, MutableSet<String>>()
        (snapshot.recentSearches + snapshot.recentListens + snapshot.favorites).forEach { track ->
            val title = DerbisPersonalOrbit.musicTitleKey(track)
            if (title.isNotBlank()) heardArtistsByTitle.getOrPut(title) { HashSet() } += DerbisPersonalOrbit.artistKeys(track)
        }
        return SmartOrbitEngine.discoveries(
            pool = pool,
            profile = profile,
            isBlocked = { track ->
                snapshot.artistExclusions.excludesTrack(track) ||
                    isRejectedAutomatic(track, rejected) ||
                    isHeardRecording(track, heardArtistsByTitle)
            }
        )
    }

    private fun isHeardRecording(track: Track, heardArtistsByTitle: Map<String, Set<String>>): Boolean {
        if (heardArtistsByTitle.isEmpty()) return false
        val artists = heardArtistsByTitle[DerbisPersonalOrbit.musicTitleKey(track)] ?: return false
        val candidateArtists = DerbisPersonalOrbit.artistKeys(track)
        return artists.isEmpty() || candidateArtists.isEmpty() || candidateArtists.any(artists::contains)
    }

    private fun isRejectedAutomatic(track: Track, rejected: Set<String>): Boolean =
        rejected.isNotEmpty() && AutoQueueTombstones.rejectionKeys(track).any(rejected::contains)

    private fun smartOrbitExclusion(): (Track) -> Boolean {
        val pool = smartOrbitPool
        val discoveries = smartOrbitDiscoveries
        val rejected = queueEngine.rejectedAutomaticKeys()
        if (pool.isEmpty && rejected.isEmpty()) return { false }
        return { track ->
            isRejectedAutomatic(track, rejected) ||
                (pool.contains(track) && discoveries.none { DerbisPersonalOrbit.sameRecording(it, track) })
        }
    }

    private fun buildSmartOrbit(current: DerbisUiState): List<Track> = DerbisPersonalOrbit.build(
        currentTrack = current.currentTrack,
        recentSearches = current.recentSearches,
        favorites = current.favorites,
        tracks = current.tracks,
        homeSections = current.homeSections,
        charts = current.charts,
        cachedOrbit = current.personalOrbitTracks,
        limit = DerbisPersonalOrbit.DISPLAY_LIMIT,
        languageCode = current.languageCode,
        discoveries = smartOrbitDiscoveries,
        excluded = smartOrbitExclusion()
    )

    private fun rankSmartOrbit(
        tracks: List<Track>,
        feedback: com.yasuda.derbis.domain.RecommendationFeedback
    ): List<Track> {
        val signals = listeningSignals ?: return tracks
        return ListeningSignalRanker.rank(
            candidates = tracks,
            profile = signals.copy(feedback = feedback),
            limit = tracks.size,
            dropSuppressed = false,
            bonusScores = smartOrbitPool.bonusScores
        )
    }

    private fun prefetchTop(tracks: List<Track>, count: Int = 8, respectHomeScroll: Boolean = false) {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        val plan = adaptivePlaybackPolicy.current(videoMode = false)
        val effectiveCount = if (plan.lowRam || plan.powerConstrained) count.coerceAtMost(3) else count
        val candidates = tracks
            .filter { it.id.isNotBlank() || it.videoUrl.isNotBlank() }
            .distinctBy { youtubePlayableTrack(it)?.id ?: it.id }
            .take(effectiveCount.coerceIn(1, 8))
        if (candidates.isEmpty()) return
        listPrefetchJob?.cancel()
        listPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            delay(if (plan.lowRam) 450L else 250L)
            if (respectHomeScroll) awaitHomeUiIdle()
            if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return@launch
            resolver.warmNetwork()
            val hotCount = if (respectHomeScroll || plan.lowRam || plan.powerConstrained) 1 else 4
            val hot = candidates.take(hotCount)
            val warmOnly = candidates.drop(hotCount)
            warmTracks(hot, concurrency = plan.concurrency, delayStepMs = plan.staggerMs, prime = true, respectHomeScroll = respectHomeScroll)
            warmTracks(warmOnly, concurrency = 1, delayStepMs = plan.staggerMs.coerceAtLeast(80L), prime = false, respectHomeScroll = respectHomeScroll)
        }
    }

    private fun cancelBackgroundWarmups(cancelList: Boolean = true) {
        prefetchJob?.cancel()
        prefetchJob = null
        cancelAdvancedQueuePrefetch()
        lyricsPrefetchJob?.cancel()
        lyricsPrefetchJob = null
        PlaybackService.clearPreparedQueueNext()
        if (cancelList) {
            listPrefetchJob?.cancel()
            listPrefetchJob = null
        }
    }

    private suspend fun warmTracks(
        tracks: List<Track>,
        concurrency: Int,
        delayStepMs: Long,
        prime: Boolean,
        respectHomeScroll: Boolean = false
    ) = coroutineScope {
        val semaphore = Semaphore(concurrency.coerceAtLeast(1))
        tracks.distinctBy { youtubePlayableTrack(it)?.id ?: it.id }.forEachIndexed { index, track ->
            launch {
                if (index > 0 && delayStepMs > 0L) delay(index * delayStepMs)
                if (respectHomeScroll) awaitHomeUiIdle()
                semaphore.withPermit {
                    if (respectHomeScroll) awaitHomeUiIdle()
                    warmTrack(track, prime)
                }
            }
        }
    }

    private suspend fun warmTrack(track: Track, prime: Boolean) {
        if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return
        val videoMode = _state.value.isVideoMode
        val youtube = youtubePlayableTrack(track)
        val resolved = if (youtube != null) {
            resolver.prefetch(youtube, videoMode)
        } else {
            val match = runCatchingPreservingCancellation {
                repository.searchSongMatch(track.title, track.artist, _state.value.languageCode)
            }.getOrNull() ?: return
            resolver.prefetch(match, videoMode)
        }
        if (resolved != null && prime) {
            if (videoMode) {
                runCatching { playbackWarmup.primeVideo(resolved) }
            } else {
                runCatching { playbackWarmup.prime(resolved) }
            }
        }
    }

    private fun currentQueue(): List<Track> {
        val snapshot = _state.value
        return snapshot.queue.ifEmpty { snapshot.searchResults }.ifEmpty { snapshot.tracks }
    }

    private fun samePlayableTrack(left: Track, right: Track): Boolean = playbackIdentity(left) == playbackIdentity(right)

    fun play() {
        if (!queueRestored.isCompleted) {
            if (pendingResumeJob?.isActive == true) return
            pendingResumeJob = viewModelScope.launch {
                queueRestored.await()
                pendingResumeJob = null
                resumeCurrentPlayback()
            }
            return
        }
        resumeCurrentPlayback()
    }

    private fun resumeCurrentPlayback() {
        val queue = queueEngine.state.value
        val current = playbackTrackAfterQueueSync(_state.value.currentTrack, queue.currentTrack) ?: return
        if (_state.value.interfaceSettings.blockAiContent && AiContentFilter.blocks(current)) {
            player.pause()
            _state.update { it.copy(isPlaying = false, playerError = "AI-generated content is blocked by AI Slop.") }
            return
        }
        if (current.streamUrl.isBlank()) {
            pendingSeekMs = queue.positionMs
            startResolve(current)
        } else {
            PlaybackService.beginExplicitPlaybackRequest()
            player.play(current, _state.value.isVideoMode, startPositionMs = resumePositionFor(current))
            _state.update { it.copy(isPlaying = true) }
        }
    }
    fun pause() {
        pendingResumeJob?.cancel()
        pendingResumeJob = null
        // A recovery resolver can complete long after the visible control was pressed. Cancel it
        // and advance its generation before pausing the service-level audio decks.
        streamTransitionId++
        playJob?.cancel()
        playJob = null
        playbackGeneration.begin("")
        streamRecoveryJob?.cancel()
        streamRecoveryJob = null
        modeSwitchJob?.cancel()
        modeSwitchJob = null
        player.pause()
        _state.update {
            it.copy(
                isPlaying = false,
                isAudioRendering = false,
                isResolving = false,
                liveRadioReconnectAttempt = 0
            )
        }
    }

    fun togglePlay() {
        if (routeJamAction(JamAction.SetPlayWhenReady(!_state.value.isPlaying))) return
        togglePlayLocal()
    }

    private fun togglePlayLocal() {
        if (pendingResumeJob?.isActive == true) {
            pause()
            return
        }
        val current = _state.value.currentTrack ?: return
        if (current.streamUrl.isBlank()) {
            play()
            return
        }
        if (current.isLiveRadio()) {
            val snapshot = _state.value
            if (snapshot.isResolving && streamRecoveryJob?.isActive == true) {
                streamRecoveryJob?.cancel()
                stopLiveRadioRecovery()
                return
            }
            val station = snapshot.liveRadioStation
            if (!snapshot.isPlaying && station != null && (snapshot.playerError != null || !player.hasMediaItem)) {
                playLiveRadio(station)
                return
            }
        }
        if (_state.value.isPlaying) {
            pause()
            if (!current.isLiveRadio()) saveLastPlaybackAsync(current, player.positionMs)
            _state.update { it.copy(isPlaying = false) }
        } else {
            play()
        }
        updateWidget()
        if (_state.value.isPlaying) {
            _state.value.currentTrack?.let(::commitDeferredPlaybackStartSideEffectsIfNeeded)
        }
    }

    fun closePlayer() {
        pendingResumeJob?.cancel()
        pendingResumeJob = null
        leaveLiveRadioQueue()
        loopCurrentQueueOnCompletion = false
        streamTransitionId++
        playbackGeneration.begin("")
        playJob?.cancel()
        modeSwitchJob?.cancel()
        streamRecoveryJob?.cancel()
        alternateModePrefetchJob?.cancel()
        youtubeEngagementJob?.cancel()
        youtubeDislikeJob?.cancel()
        youtubeCommentsJob?.cancel()
        youtubeCommentsPageJob?.cancel()
        youtubeCommentReplyJobs.values.forEach { it.cancel() }
        youtubeCommentReplyJobs.clear()
        youtubeCommentContinuationHistory.clear()
        youtubeEngagementGeneration.incrementAndGet()
        prefetchJob?.cancel()
        motionArtworkJob?.cancel()
        motionArtworkRequestKey = null
        motionArtworkPrefetchJob?.cancel()
        lyricsJob?.cancel()
        lyricsPrefetchJob?.cancel()
        sponsorJob?.cancel()
        radioJob?.cancel()
        radioJob = null
        PlaybackService.cancelSleepTimer()
        sponsorSegments = emptyList()
        sponsorSkipTracker.reset()
        cancelBackgroundWarmups(cancelList = true)
        pendingSeekMs = 0L
        queueIndex = -1
        flushListenSession()
        player.stop()
        queueEngine.clear()
        val leavingPlayer = _state.value.selectedTab == DerbisTab.Player
        _state.update {
            it.copy(
                selectedTab = if (it.selectedTab == DerbisTab.Player) DerbisTab.Home else it.selectedTab,
                currentTrack = null,
                liveRadioStation = null,
                liveRadioNowPlaying = "",
                liveRadioReconnectAttempt = 0,
                youtubeEngagement = YoutubeEngagementState(),
                queue = emptyList(),
                queueCurrentIndex = -1,
                queueUndoAvailable = false,
                queueHistoryCount = 0,
                radioEnabled = false,
                sleepTimerMinutes = 0,
                sleepTimerEndOfTrack = false,
                sleepTimerDeadlineElapsedRealtimeMs = 0L,
                sleepTimerTotalMs = 0L,
                showSleepTimer = false,
                isPlaying = false,
                isAudioRendering = false,
                pendingVideoMode = null,
                isResolving = false,
                positionMs = 0L,
                bufferedPositionMs = 0L,
                durationMs = 0L,
                motionArtwork = null,
                motionArtworkLoading = false,
                showQueue = false,
                showLyrics = false,
                lyrics = emptyList(),
                lyricsSections = emptyList(),
                lyricsLoading = false,
                lyricsSynced = false,
                lyricsProvider = "",
                lyricsTranslationState = LyricsTranslationState.DISABLED,
                activeLyric = null
            )
        }
        if (leavingPlayer) {
            restorePlayerReturnDetail()
        } else {
            playerReturnDetail = null
        }
        lastPlaybackSaveJob?.cancel()
        lastPlaybackSaveJob = viewModelScope.launch(Dispatchers.IO) {
            preferences.saveLastPlayback(null, 0L)
            queueEngine.flush()
        }
        updateWidget()
    }

    fun exitApplication(onReady: (terminateProcess: Boolean) -> Unit) {
        if (exitingApplication) return
        exitingApplication = true
        playJob?.cancel()
        modeSwitchJob?.cancel()
        streamRecoveryJob?.cancel()
        radioJob?.cancel()
        resumeShortcutJob?.cancel()
        val current = _state.value.currentTrack
        // pause() cancels the service transition and clears its crossfade position, so capture
        // the logical incoming deck before pausing the outgoing primary deck.
        val currentPositionMs = current?.let(::currentQueuePlaybackPosition)
        pause()
        val positionMs = playbackPositionForExit(
            playerPositionMs = currentPositionMs,
            pendingSeekMs = pendingSeekMs,
            selectedPositionMs = queueEngine.state.value.positionMs,
            isResolving = _state.value.isResolving
        )
        recognitionController.cancel()
        if (jamControllerDelegate.isInitialized()) jamController.close()
        viewModelScope.launch {
            lastPlaybackSaveJob?.join()
            liveRadioPlaybackSaveJob?.join()
            withContext(Dispatchers.IO) {
                if (current?.isLiveRadio() != true) {
                    preferences.saveLastPlayback(current, positionMs)
                    queueEngine.updatePosition(positionMs)
                }
                queueEngine.flush()
                preferences.flush()
            }
            PlaybackService.stopForAppExit()
            val terminateProcess = withContext(Dispatchers.IO) {
                runCatchingPreservingCancellation {
                    val work = WorkManager.getInstance(getApplication<Application>())
                        .getWorkInfosByTag("derbis_offline_export")
                        .get(5L, java.util.concurrent.TimeUnit.SECONDS)
                    canTerminateProcessForExit(work.map { it.state })
                }.getOrDefault(false)
            }
            onReady(terminateProcess)
        }
    }

    fun next() {
        if (routeJamAction(JamAction.Next)) return
        nextLocal()
    }

    private fun nextLocal() {
        if (_state.value.currentTrack?.isLiveRadio() == true) return
        val nextTrack = queueEngine.next(respectRepeatOne = false)
        if (nextTrack != null) {
            startResolve(nextTrack)
            return
        }
        if (queueEngine.state.value.radioEnabled) ensureRadioTail(force = true, playWhenReady = true)
    }

    fun previous() {
        if (routeJamAction(JamAction.Previous)) return
        previousLocal()
    }

    private fun previousLocal() {
        if (_state.value.currentTrack?.isLiveRadio() == true) return
        if (player.positionMs > 5_000L) {
            player.seekTo(0L)
            queueEngine.updatePosition(0L)
            _state.update { it.copy(positionMs = 0L) }
            return
        }
        queueEngine.previous()?.let(::startResolve)
    }

    fun seekTo(progress: Float) {
        if (_state.value.currentTrack?.isLiveRadio() == true) return
        val duration = _state.value.durationMs.coerceAtLeast(1L)
        val target = (duration * progress.coerceIn(0f, 1f)).toLong()
        if (routeJamAction(JamAction.Seek(target))) return
        seekToPositionMs(target)
    }

    fun seekBy(deltaMs: Long) {
        if (deltaMs == 0L) return
        if (_state.value.currentTrack?.isLiveRadio() == true) return
        val currentPosition = player.positionMs.coerceAtLeast(0L)
        val duration = player.durationMs.takeIf { it > 0L } ?: _state.value.durationMs
        val unboundedTarget = (currentPosition + deltaMs).coerceAtLeast(0L)
        val target = if (duration > 0L) unboundedTarget.coerceAtMost(duration) else unboundedTarget
        if (routeJamAction(JamAction.Seek(target))) return
        seekToPositionMs(target)
    }

    private suspend fun loadFallbackHome(
        languageCode: String,
        requestGeneration: Long,
        deferUntilHomeIdle: Boolean
    ) {
        val tasteIds = preferences.tastes()
        val queries = withContext(Dispatchers.Default) {
            (DerbisLocalizedDiscovery.homeBoostQueries(languageCode, tasteIds) +
                moodEngine.queriesForTastes(tasteIds, languageCode))
                .distinct()
                .take(12)
        }
        val tracks = try {
            repository.home(queries, languageCode)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Timber.w(error, "Fallback home refresh failed")
            emptyList()
        }
        if (
            !currentCoroutineContext().isActive ||
            homeFeedRequestGeneration.get() != requestGeneration ||
            _state.value.languageCode != languageCode
        ) return

        if (tracks.isEmpty()) {
            val emptyMessage = DerbisStrings.forCode(languageCode).homeRemoteEmpty
            _state.update { current ->
                if (current.languageCode != languageCode) current
                else current.copy(
                    isLoadingHome = false,
                    homeError = if (current.homeSections.isEmpty() && current.tracks.isEmpty()) {
                        HomeOfflinePolicy.homeErrorAfterRemoteFailure(
                            deviceOffline = current.isDeviceOffline,
                            fallback = emptyMessage
                        )
                    } else {
                        current.homeError
                    }
                )
            }
            return
        }

        val fallbackSection = com.yasuda.derbis.domain.HomeSection(
            DerbisContentLocales.forLanguage(languageCode).quickSectionTitle,
            tracks.take(20)
        )
        val shouldPublishSection = _state.value.homeSections.isEmpty()
        if (deferUntilHomeIdle && shouldPublishSection) awaitHomeUiIdle()
        if (
            !currentCoroutineContext().isActive ||
            homeFeedRequestGeneration.get() != requestGeneration ||
            _state.value.languageCode != languageCode
        ) return

        _state.update { current ->
            if (current.languageCode != languageCode) current
            else current.copy(
                homeSections = if (shouldPublishSection) listOf(fallbackSection) else current.homeSections,
                tracks = tracks,
                isLoadingHome = false,
                homeError = null,
                smartScore = calculateSmartScore(moodEngine.buildQueue(current.selectedMood, tracks)),
                cacheReport = repository.cacheReport()
            )
        }
        withContext(Dispatchers.IO) {
            preferences.saveHomeSections(listOf(fallbackSection), languageCode)
        }
        persistHomeSnapshot()
        val startupPlan = homeStartupWorkPlan()
        if (!dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) {
            viewModelScope.launch(Dispatchers.IO) {
                if (deferUntilHomeIdle) awaitHomeUiIdle(startupPlan)
                if (dataSaverBlocksBackgroundNetwork(_state.value.interfaceSettings)) return@launch
                DerbisArtworkCache.preloadHome(
                    getApplication<Application>().applicationContext,
                    tracks,
                    startupPlan.refreshedArtworkCount
                )
            }
            prefetchTop(tracks, startupPlan.refreshedArtworkCount, respectHomeScroll = deferUntilHomeIdle)
        }
    }

    private fun searchMood(mood: Mood) {
        val query = moodEngine.tagQueryFor(mood, _state.value.languageCode)
        _state.update { it.copy(query = query) }
        searchNow(query)
    }

    private fun saveLastPlaybackAsync(track: Track?, positionMs: Long) {
        if (track?.isLiveRadio() == true) return
        if (lastPlaybackSaveJob?.isActive == true) return
        val stableTrack = track?.copy(streamUrl = "", videoStreamUrl = "")
        lastPlaybackSaveJob = viewModelScope.launch(Dispatchers.IO) {
            preferences.saveLastPlayback(stableTrack, positionMs)
        }
    }

    /** Uses the incoming deck during a logical crossfade handoff, never the outgoing primary deck. */
    private fun currentQueuePlaybackPosition(track: Track): Long =
        PlaybackService.crossfadeProgressFlow.value
            .incomingPlaybackFor(playbackQueueIdentity(track))
            ?.positionMs
            ?: player.positionMs.coerceAtLeast(0L)

    private fun startTicker() {
        viewModelScope.launch {
            var lastBackgroundUiUpdateMs = 0L
            var lastQueueUpdateMs = 0L
            var lastPlaybackSaveMs = 0L
            var lastProgressTrackId: String? = null
            var lastProgressPositionMs = -1L
            var lastProgressAdvanceElapsedMs = 0L
            while (isActive && !exitingApplication) {
                val snapshot = _state.value
                val current = snapshot.currentTrack
                val incomingCrossfadePlayback = current?.let { track ->
                    PlaybackService.crossfadeProgressFlow.value.incomingPlaybackFor(playbackQueueIdentity(track))
                }
                val duration = current?.let { effectiveDuration(it) } ?: player.durationMs

                val sponsorMediaKey = current?.id
                if (
                    incomingCrossfadePlayback == null &&
                    snapshot.sponsorBlockEnabled &&
                    sponsorSegments.isNotEmpty() &&
                    sponsorMediaKey != null &&
                    player.isPlaying
                ) {
                    sponsorSkipTracker
                        .planSkip(sponsorMediaKey, player.positionMs, sponsorSegments)
                        ?.let(player::seekTo)
                }

                val nowElapsed = android.os.SystemClock.elapsedRealtime()
                if (listenSessionTrack != null && player.isPlaying && listenTickElapsedMs > 0L && incomingCrossfadePlayback == null) {
                    val delta = nowElapsed - listenTickElapsedMs
                    if (delta in 1..2_000L) listenSessionAccumulatedMs += delta
                    maybeRecordSignificantListen(duration)
                    maybePersistListenSession()
                }
                listenTickElapsedMs = nowElapsed

                val position = incomingCrossfadePlayback?.positionMs ?: if (!player.isPlaying && player.positionMs == 0L && pendingSeekMs > 0L) {
                    pendingSeekMs
                } else {
                    player.positionMs
                }
                val rawRendering = incomingCrossfadePlayback != null || player.isRendering
                val trackId = current?.id
                if (trackId != lastProgressTrackId || !rawRendering || position != lastProgressPositionMs) {
                    lastProgressTrackId = trackId
                    lastProgressPositionMs = position
                    lastProgressAdvanceElapsedMs = nowElapsed
                }
                val audioRendering = rawRendering &&
                    (current?.isLiveRadio() == true || nowElapsed - lastProgressAdvanceElapsedMs < 1_250L)
                val buffered = incomingCrossfadePlayback?.bufferedPositionMs
                    ?: (player.bufferedPositionMs / 1_000L) * 1_000L
                val active = lyricsEngine.currentLine(position, snapshot.lyrics)
                val playbackStateChanged = snapshot.isPlaying != player.isPlaying ||
                    snapshot.isAudioRendering != audioRendering
                val shouldPublishUi = snapshot.selectedTab == DerbisTab.Player ||
                    snapshot.showLyrics ||
                    nowElapsed - lastBackgroundUiUpdateMs >= 1_000L ||
                    playbackStateChanged ||
                    snapshot.durationMs != duration
                if (shouldPublishUi) {
                    _state.update {
                        it.copy(
                            positionMs = position,
                            bufferedPositionMs = buffered.coerceAtLeast(position),
                            durationMs = duration,
                            isPlaying = player.isPlaying,
                            isAudioRendering = audioRendering,
                            activeLyric = active
                        )
                    }
                    lastBackgroundUiUpdateMs = nowElapsed
                }

                if (current != null && nowElapsed - lastQueueUpdateMs >= 1_000L) {
                    queueEngine.updatePosition(position)
                    lastQueueUpdateMs = nowElapsed
                }
                if (current != null && player.isPlaying && nowElapsed - lastPlaybackSaveMs >= 4_000L) {
                    saveLastPlaybackAsync(current, position)
                    lastPlaybackSaveMs = nowElapsed
                }
                if (playbackStateChanged) {
                    updateWidget()
                }
                delay(if (snapshot.showLyrics) 50L else 500L)
            }
        }
    }


    private suspend fun resolveForPlayback(track: Track): Track {
        if (track.isPersonalCollectionTrack()) return resolver.resolve(track)
        if (isYoutubeShortTrack(track)) return resolvePlayableTrack(track)
        if (com.yasuda.derbis.data.needsCatalogYoutubeIdentity(track)) return resolvePlayableTrack(track)
        val errors = mutableListOf<String>()
        try {
            return preserveEditorialArtwork(track, resolvePlayableTrack(track))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            error.message?.takeIf(String::isNotBlank)?.let(errors::add)
        }
        val attemptedCandidates = mutableSetOf(track.id)
        for (genericOnly in listOf(false, true)) {
            if (genericOnly && _state.value.isVideoMode) break
            val candidates = searchPlayableCandidates(track, genericOnly)
            if (!genericOnly && candidates.isEmpty()) break
            for (candidate in candidates) {
                if (!attemptedCandidates.add(candidate.id)) continue
                tryPlayableCandidate(track, candidate, errors)?.let { return it }
            }
        }
        val reason = errors.firstOrNull() ?: "YouTube non ha fornito uno stream audio riproducibile per ${track.title}"
        throw IllegalStateException(reason)
    }

    private suspend fun tryPlayableCandidate(track: Track, candidate: Track, errors: MutableList<String>): Track? {
        val carried = DerbisPersonalOrbit.preferAlbumArtwork(candidate, track)
        val selected = if (_state.value.isVideoMode) {
            youtubePlayableTrack(carried, preferVideo = true) ?: youtubePlayableTrack(carried) ?: carried
        } else {
            youtubePlayableTrack(carried) ?: carried
        }
        return try {
            preserveEditorialArtwork(track, resolvePlayableTrack(selected))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            error.message
                ?.takeIf(String::isNotBlank)
                ?.let { errors += "${candidate.title} - ${candidate.artist}: $it" }
            resolver.invalidate(selected, _state.value.isVideoMode)
            null
        }
    }

    private suspend fun searchPlayableCandidates(track: Track, genericOnly: Boolean = false): List<Track> {
        val base = "${track.title} ${track.artist}".trim()
        val queries = if (_state.value.isVideoMode) {
            listOf("$base official music video", "$base official video", "$base music video", base)
        } else {
            listOf(base, "$base official audio", "$base official video", "$base visual video", "$base topic")
        }.map(String::trim).filter { it.length >= 2 }.distinct()
        val candidates = LinkedHashMap<String, Track>()
        for (query in queries) {
            val matches = if (_state.value.isVideoMode) {
                repository.searchMusicVideos(query, 8, _state.value.languageCode)
            } else if (genericOnly) {
                repository.search(query, 8, _state.value.languageCode)
            } else {
                repository.searchForPlayback(query, 8, _state.value.languageCode) { candidates ->
                    candidates.filter { isPlaybackCandidateCompatible(track, it) }
                }
            }
            matches.forEach { candidate ->
                if (candidate.id.isNotBlank() && !candidates.containsKey(candidate.id)) candidates[candidate.id] = candidate
            }
            if (candidates.size >= 10) break
        }
        return candidates.values
            .filter { isPlaybackCandidateCompatible(track, it) }
            .sortedByDescending { candidate ->
                if (_state.value.isVideoMode) {
                    videoPlaybackCandidateScore(track, candidate)
                } else {
                    playbackCandidateScore(track, candidate)
                }
            }
            .take(10)
    }

    private suspend fun resolvePlayableTrack(track: Track): Track {
        val resolved = providerRouter.resolve(track.copy(streamUrl = ""), _state.value.isVideoMode)
        if (resolved.id != track.id) {
            throw IllegalStateException("Resolver bloccato: il brano risolto non corrisponde al brano selezionato")
        }
        if (resolved.streamUrl.isBlank()) {
            throw IllegalStateException("YouTube non ha fornito uno stream audio riproducibile per ${track.title}")
        }
        return resolved
    }

    private suspend fun preferredVideoPlaybackTrack(track: Track): Track? {
        val sourceId = PlaybackSourceIdentity.sourceVideoId(track)
        val cacheKey = track.audioVideoId.trim()
            .takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches)
            .orEmpty()
            .ifBlank { sourceId }
            .ifBlank { playbackIdentity(track) }
        verifiedVideoIdentityCache[cacheKey]?.let { candidate ->
            return track.withVerifiedVideoCandidate(candidate, sourceId)
        }

        val query = "${track.title} ${track.artist} official music video".trim()
        val (watchCandidates, searchCandidates) = coroutineScope {
            val watch = async(Dispatchers.IO) {
                withTimeoutOrNull(VIDEO_IDENTITY_LOOKUP_TIMEOUT_MS) {
                    repository.getWatchPlaylist(track, _state.value.languageCode, limit = 3)
                }
            }
            val search = async(Dispatchers.IO) {
                withTimeoutOrNull(VIDEO_IDENTITY_LOOKUP_TIMEOUT_MS) {
                    repository.searchMusicVideos(query, 8, _state.value.languageCode)
                }.orEmpty()
            }
            val playlist = watch.await()
            val primary = playlist?.tracks?.firstOrNull { it.videoId == sourceId }
                ?: playlist?.tracks?.firstOrNull()
            val related = sequenceOf(primary, primary?.counterpart)
                .filterNotNull()
                .map { item -> item.asVideoCandidate(track) }
                .toList()
            related to search.await()
        }

        val authoritativeIds = watchCandidates.map(::videoCandidateId).filter { it.isNotBlank() }.toSet()
        val selected = selectPreferredVideoPlaybackCandidate(
            track,
            watchCandidates + searchCandidates,
            authoritativeIds
        )
        if (selected != null) {
            verifiedVideoIdentityCache[cacheKey] = selected
            return track.withVerifiedVideoCandidate(selected, sourceId)
        }

        return youtubePlayableTrack(track, preferVideo = true)
    }

    private fun YoutubeMusicWatchTrack.asVideoCandidate(seed: Track): Track {
        val resolvedArtist = artists.joinToString(", ") { artist -> artist.name }.ifBlank { seed.artist }
        return seed.copy(
            id = videoId,
            title = title.ifBlank { seed.title },
            artist = resolvedArtist,
            album = albumTitle.ifBlank { seed.album },
            durationMs = durationMs.takeIf { it > 0L } ?: seed.durationMs,
            videoUrl = "https://www.youtube.com/watch?v=$videoId",
            thumbnailUrl = thumbnailUrl.ifBlank { seed.thumbnailUrl },
            largeThumbnailUrl = thumbnailUrl.ifBlank { seed.largeThumbnailUrl },
            videoType = videoType,
            artistBrowseIds = artists.map { artist -> artist.browseId }.filter { it.isNotBlank() }
        )
    }

    private fun Track.withVerifiedVideoCandidate(candidate: Track, sourceId: String): Track? {
        val videoId = youtubeVideoId(candidate.videoUrl)
            .ifBlank { candidate.id.trim() }
            .takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches)
            ?: return null
        val targetVideoTyped = videoType.contains("OMV", ignoreCase = true) ||
            videoType.contains("UGC", ignoreCase = true)
        if (!targetVideoTyped && videoId == sourceId.trim()) return null
        return copy(
            videoUrl = "https://www.youtube.com/watch?v=$videoId",
            counterpartVideoId = videoId,
            videoType = candidate.videoType,
            audioVideoId = audioVideoId.ifBlank { sourceId }
        )
    }

    private fun isLocalPlaybackTrack(track: Track): Boolean {
        val stream = track.streamUrl.trim()
        return track.source.equals("Offline", ignoreCase = true) ||
            track.isPersonalCollectionTrack() ||
            stream.startsWith("content://", ignoreCase = true) ||
            stream.startsWith("file://", ignoreCase = true)
    }

    private fun effectiveDuration(track: Track): Long {
        return player.durationMs.takeIf { it > 0L } ?: track.durationMs
    }

    private fun calculateSmartScore(queue: List<Track>): Int {
        if (queue.isEmpty()) return 0
        val replay = queue.sumOf { it.replayScore } / queue.size
        val cache = queue.sumOf { it.cacheScore } / queue.size
        return ((replay * 0.68f) + (cache * 0.32f)).toInt().coerceIn(0, 100)
    }

    private fun instantAlbumRecommendations(state: DerbisUiState, limit: Int = 10): List<AlbumHit> {
        return instantAlbumRecommendationsFromTracks(
            primary = listOfNotNull(state.currentTrack) + state.recentListens + state.favorites + state.recentSearches,
            secondary = state.personalOrbitTracks + state.tracks + state.homeSections.flatMap { it.tracks } + state.charts,
            limit = limit,
            profile = state.smartProfile
        )
    }

    private fun instantAlbumRecommendationsFromTracks(
        primary: List<Track>,
        secondary: List<Track>,
        limit: Int,
        profile: SmartMusicProfile = _state.value.smartProfile
    ): List<AlbumHit> {
        fun candidates(source: List<Track>): List<Pair<Track, AlbumHit>> =
            mergeTracks(emptyList(), source).mapNotNull { track ->
                homeAlbumHitFromTrack(track)?.let { album -> track to album }
            }

        val primaryCandidates = candidates(primary)
        val albumCandidates = primaryCandidates + candidates(secondary)

        return albumCandidates
            .asSequence()
            .sortedWith(
                compareByDescending<Pair<Track, AlbumHit>> {
                    smartAlbumScore(it.second.title, it.second.artist, profile)
                }.thenByDescending { it.first.replayScore + it.first.cacheScore }
            )
            .distinctBy { albumRecommendationDeduplicationKey(it.second) }
            .map { it.second }
            .take(limit)
            .toList()
    }

    private fun mergeAlbums(primary: List<AlbumHit>, secondary: List<AlbumHit>): List<AlbumHit> {
        val map = LinkedHashMap<String, AlbumHit>()

        primary.forEach { album ->
            if (album.title.isBlank() || album.artist.isBlank() || album.thumbnailUrl.isBlank()) return@forEach
            map.putIfAbsent(albumRecommendationDeduplicationKey(album), album)
        }

        secondary.forEach { album ->
            if (album.title.isBlank() || album.artist.isBlank() || album.thumbnailUrl.isBlank()) return@forEach
            val key = albumRecommendationDeduplicationKey(album)
            val remote = map[key]
            if (remote == null) {
                map[key] = album
            } else {
                map[key] = remote.copy(
                    browseId = remote.browseId.ifBlank { album.browseId },
                    upc = remote.upc.ifBlank { album.upc }
                )
            }
        }
        return map.values.toList()
    }


    private fun beginListenSession(track: Track) {
        flushListenSession()
        listenSessionTrack = track.copy(streamUrl = "", videoStreamUrl = "")
        listenSessionStartedAt = System.currentTimeMillis()
        listenSessionAccumulatedMs = 0L
        listenSessionCompleted = false
        listenSessionSignificant = false
        listenTickElapsedMs = android.os.SystemClock.elapsedRealtime()
        listenSessionPersistedMs = 0L
        val startedAt = listenSessionStartedAt
        viewModelScope.launch(Dispatchers.IO) { scrobbling.nowPlaying(track, startedAt) }
    }

    fun beginLastFmAuthorization(apiKey: String, sharedSecret: String) {
        viewModelScope.launch(Dispatchers.IO) {
            lastFmScrobbling.saveApiCredentials(apiKey, sharedSecret)
            val authorizationProof = lastFmScrobbling.requestToken()
            val url = authorizationProof?.let(lastFmScrobbling::authorizationUrl)
            pendingLastFmToken = authorizationProof.takeIf { url != null }
            _state.update {
                it.copy(
                    lastFmAuthorizationPending = pendingLastFmToken != null,
                    lastFmConfigured = false
                )
            }
            url?.let { _integrationAuthorizationUrls.emit(it) }
        }
    }

    fun completeLastFmAuthorization() {
        viewModelScope.launch(Dispatchers.IO) {
            val authorizationProof = pendingLastFmToken ?: return@launch
            val configured = lastFmScrobbling.completeAuthorization(authorizationProof)
            if (configured) pendingLastFmToken = null
            _state.update {
                it.copy(
                    lastFmAuthorizationPending = !configured,
                    lastFmConfigured = configured
                )
            }
        }
    }

    fun clearLastFmAuthorization() {
        pendingLastFmToken = null
        viewModelScope.launch(Dispatchers.IO) {
            lastFmScrobbling.clear()
            _state.update { it.copy(lastFmAuthorizationPending = false, lastFmConfigured = false) }
        }
    }

    fun saveListenBrainzToken(token: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(listenBrainzConfigured = listenBrainzScrobbling.saveToken(token)) }
        }
    }

    fun clearListenBrainzToken() {
        viewModelScope.launch(Dispatchers.IO) {
            listenBrainzScrobbling.clear()
            _state.update { it.copy(listenBrainzConfigured = false) }
        }
    }

    fun saveAudDToken(token: String) {
        viewModelScope.launch(Dispatchers.IO) {
            DerbisRecognitionCenter.configureAudD(derbisContext, token)
            resetRecognitionCollector()
            _state.update { it.copy(audDConfigured = DerbisRecognitionCenter.isFallbackConfigured) }
        }
    }

    fun clearAudDToken() {
        viewModelScope.launch(Dispatchers.IO) {
            DerbisRecognitionCenter.clearAudD(derbisContext)
            resetRecognitionCollector()
            _state.update { it.copy(audDConfigured = false) }
        }
    }

    private data class ListenSession(
        val track: Track,
        val startedAt: Long,
        val listenedMs: Long,
        val completed: Boolean
    )

    private fun takeListenSession(): ListenSession? {
        val track = listenSessionTrack ?: return null
        val session = ListenSession(track, listenSessionStartedAt, listenSessionAccumulatedMs, listenSessionCompleted)
        listenSessionTrack = null
        listenSessionAccumulatedMs = 0L
        listenSessionCompleted = false
        listenSessionSignificant = false
        listenSessionPersistedMs = 0L
        return session.takeIf { it.listenedMs >= ListeningPulseEngine.MIN_LISTEN_MS }
    }

    private fun flushListenSession() {
        val session = takeListenSession() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            scrobbling.scrobble(session.track, session.startedAt, session.listenedMs)
            listeningPulseStore.record(session.track, session.listenedMs, session.completed, session.startedAt)
            refreshListeningPulse()
        }
    }

    private fun flushListenSessionBlocking() {
        val session = takeListenSession() ?: return
        listeningPulseStore.recordSync(session.track, session.listenedMs, session.completed, session.startedAt)
    }

    private fun maybePersistListenSession() {
        val track = listenSessionTrack ?: return
        val listenedMs = listenSessionAccumulatedMs
        if (listenedMs < ListeningPulseEngine.MIN_LISTEN_MS) return
        if (listenedMs - listenSessionPersistedMs < LISTEN_SESSION_FLUSH_INTERVAL_MS) return
        if (listenSessionPersistJob?.isActive == true) return
        val startedAt = listenSessionStartedAt
        listenSessionPersistJob = viewModelScope.launch(Dispatchers.IO) {
            scrobbling.scrobble(track, startedAt, listenedMs)
            listeningPulseStore.record(track, listenedMs, completed = false, startedAt = startedAt)
            if (listenSessionStartedAt == startedAt && listenSessionTrack?.id == track.id) {
                listenSessionPersistedMs = maxOf(listenSessionPersistedMs, listenedMs)
            }
            refreshListeningPulse()
        }
    }

    private fun refreshListeningPulse(force: Boolean = false) {
        if (listeningPulseRefreshJob?.isActive == true) return
        val now = android.os.SystemClock.elapsedRealtime()
        val waitMs = if (force) 0L else (PULSE_REFRESH_THROTTLE_MS - (now - lastListeningPulseRefreshMs)).coerceAtLeast(0L)
        listeningPulseRefreshJob = viewModelScope.launch(Dispatchers.IO) {
            if (waitMs > 0L) delay(waitMs)
            val events = listeningPulseStore.eventsWindow()
            val recent = listeningPulseStore.recentTracks()
            val mostPlayed = listeningPulseStore.mostPlayedTracks()
            val pulse = listeningPulseEngine.build(events)
            listeningRecapRepository.invalidateCache()
            if (_state.value.showListeningRecap) {
                refreshListeningRecap(force = true)
            }
            lastListeningPulseRefreshMs = android.os.SystemClock.elapsedRealtime()
            val signalSnapshot = _state.value
            val signals = com.yasuda.derbis.domain.ListeningSignalEngine.build(
                events = events,
                favorites = signalSnapshot.favorites,
                playlistTracks = signalSnapshot.playlists.flatMap { it.tracks },
                followedArtists = signalSnapshot.followedArtists.map { it.name }
            )
            listeningSignals = signals
            smartOrbitMutex.withLock { smartOrbitPool = smartOrbitStore.load() }
            withContext(Dispatchers.Main) { refreshSmartOrbit() }
            _state.update { current ->
                val updated = current.copy(
                    listeningPulse = pulse,
                    recentListens = recent,
                    mostPlayedTracks = mostPlayed,
                    personalOrbitTracks = rankSmartOrbit(current.personalOrbitTracks, current.recommendationFeedback)
                )
                val localAlbums = instantAlbumRecommendations(updated, HOME_ALBUM_RECOMMENDATION_LIMIT)
                val rankedAlbums = rankAlbumRecommendations(
                    remote = current.homeAlbums,
                    instant = localAlbums,
                    state = updated,
                    limit = HOME_ALBUM_RECOMMENDATION_LIMIT
                )
                val hasPersonalSignals = albumRecommendationSeeds(updated).any { it.artist.isNotBlank() || it.album.isNotBlank() }
                updated.copy(
                    homeAlbums = when {
                        rankedAlbums.isNotEmpty() -> rankedAlbums
                        hasPersonalSignals -> emptyList()
                        else -> current.homeAlbums
                    }
                )
            }
        }
    }

    private fun recordSmartPlayback(track: Track) {
        recordSmartProfile { smartMusicProfileStore.recordPlayback(track.copy(streamUrl = "", videoStreamUrl = "")) }
    }

    private fun recordSmartCompletion(track: Track) {
        recordSmartProfile { smartMusicProfileStore.recordCompletion(track.copy(streamUrl = "", videoStreamUrl = "")) }
    }

    private fun recordSmartFavorite(track: Track, added: Boolean) {
        recordSmartProfile { smartMusicProfileStore.recordFavorite(track.copy(streamUrl = "", videoStreamUrl = ""), added) }
    }

    private fun recordSmartDownload(track: Track) {
        recordSmartProfile { smartMusicProfileStore.recordDownload(track.copy(streamUrl = "", videoStreamUrl = "")) }
    }

    private fun recordSmartAlbumOpen(album: AlbumHit) {
        recordSmartProfile { smartMusicProfileStore.recordAlbumOpen(album) }
    }

    private fun recordSmartProfile(block: () -> SmartMusicProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = runCatching { block() }.getOrNull() ?: return@launch
            _state.update { current ->
                val personalizedState = current.copy(smartProfile = profile)
                val localAlbums = instantAlbumRecommendations(personalizedState, HOME_ALBUM_RECOMMENDATION_LIMIT)
                val boostedAlbums = rankAlbumRecommendations(
                    remote = current.homeAlbums,
                    instant = localAlbums,
                    state = personalizedState,
                    limit = HOME_ALBUM_RECOMMENDATION_LIMIT
                )
                val hasPersonalSignals = albumRecommendationSeeds(personalizedState).any { it.artist.isNotBlank() || it.album.isNotBlank() }
                current.copy(
                    smartProfile = profile,
                    homeAlbums = when {
                        boostedAlbums.isNotEmpty() -> boostedAlbums
                        hasPersonalSignals -> emptyList()
                        else -> current.homeAlbums
                    }
                )
            }
        }
    }

    private fun smartAlbumScore(albumTitle: String, artistName: String, profile: SmartMusicProfile): Int {
        val album = albumRecommendationTextKey(albumTitle)
        val artist = albumRecommendationTextKey(artistName)
        val albumScore = profile.topAlbums.firstOrNull { seed ->
            val label = albumRecommendationTextKey(seed.label)
            album.isNotBlank() && label.contains(album) && (artist.isBlank() || label.contains(artist))
        }?.weight ?: 0
        val artistScore = profile.topArtists.firstOrNull { seed -> albumRecommendationTextKey(seed.label) == artist }?.weight ?: 0
        return albumScore * 3 + artistScore * 2
    }

    private fun mergeTracks(old: List<Track>, incoming: List<Track>): List<Track> {
        val map = LinkedHashMap<String, Track>()
        old.forEach { map[it.id] = it }
        incoming.forEach { map[it.id] = it }
        return map.values.toList()
    }

    private companion object {
        private const val RESUME_SHORTCUT_RESTORE_TIMEOUT_MS = 3_000L
        private const val CHART_CACHE_FRESH_MS = 60L * 60L * 1000L
        private const val CHART_PRIME_REGION_COUNT = 28
        private const val CHART_ARTWORK_BATCH_SIZE = 10
        private const val HOME_ARTIST_SHELF_SIZE = 20
        private const val HOME_ARTIST_HISTORY_LIMIT = 72
        private const val HOME_ARTIST_CANDIDATE_LIMIT = 72
        private const val HOME_ARTIST_RESOLUTION_CONCURRENCY = 4
        private const val HOME_ARTIST_FAST_TIMEOUT_MS = 5_200L
        private const val HOME_ARTIST_TOTAL_TIMEOUT_MS = 18_000L
        private const val VIDEO_IDENTITY_LOOKUP_TIMEOUT_MS = 9_000L
        private const val VERIFIED_VIDEO_IDENTITY_CACHE_SIZE = 64
        private const val HOME_ARTIST_STARTUP_GRACE_MS = 850L
        private const val HOME_STARTUP_STREAM_PREFETCH_COUNT = 2
        private const val HOME_STARTUP_METADATA_REFRESH_COUNT = 4
        private const val HOME_RESONANCE_REFRESH_INTERVAL_MS = 12L * 60L * 60L * 1000L
        private const val HOME_RESONANCE_COMMENTS_TTL_MS = 5L * 60L * 1000L
        private const val HOME_ALBUM_RECOMMENDATION_LIMIT = 20
        private const val HOME_ALBUM_REMOTE_CANDIDATE_LIMIT = 32
        private const val HOME_ALBUM_REMOTE_CONCURRENCY = 4
        private const val HOME_ALBUM_SEED_LIMIT = 16
        private val GLOBAL_HOME_ARTIST_FALLBACKS = listOf(
            "The Weeknd", "Drake", "Taylor Swift", "Billie Eilish", "SZA",
            "Travis Scott", "Dua Lipa", "Post Malone", "Ariana Grande", "Kendrick Lamar",
            "Bruno Mars", "Beyoncé", "Rihanna", "Ed Sheeran", "Lady Gaga",
            "Bad Bunny", "Doja Cat", "Coldplay", "Imagine Dragons", "Lana Del Rey",
            "Olivia Rodrigo", "Sabrina Carpenter", "Miley Cyrus", "Harry Styles"
        )
        private const val OFFICIAL_METADATA_MAX_BATCH_SIZE = 8
        private const val FRESH_APPLE_ARTWORK_LIMIT = 21
        private const val OFFICIAL_METADATA_CONCURRENCY = 2
        const val LISTEN_SESSION_FLUSH_INTERVAL_MS = 30_000L
        const val PULSE_REFRESH_THROTTLE_MS = 5_000L
        val WIDGET_DEFAULT_ACCENT = 0xFF6EE7FF.toInt()
        const val MIX_RADIO_LIMIT = 25
        const val MIX_SEARCH_LIMIT = 40
        const val MIX_HISTORY_DAYS = 180
        const val MIX_LAB_PLAYLIST_TAG = "Mix Lab"
        const val MIX_SURPRISE_ANCHORS = 3
        const val MIX_UNAVAILABLE_MARKER = "derbis_mix_unavailable"
        const val JAM_TRACK_SOURCE = "jam"
        const val JAM_DISPLAY_NAME_MAX_LENGTH = 32
        const val LIVE_RADIO_RECOVERY_STABLE_MS = 10_000L
        const val LIVE_RADIO_MAX_SESSION_RECOVERIES = 8
        const val LIVE_RADIO_SIBLING_LOOKUP_TIMEOUT_MS = 6_000L
    }

    override fun onCleared() {
        DerbisWidgetBridge.clear()
        if (recognitionCollectorJob != null) {
            recognitionCollectorJob?.cancel()
            recognitionController.cancel()
        }
        recognitionHistoryJob?.cancel()
        recognitionMatchJob?.cancel()
        networkTestJob?.cancel()
        jamStateJob?.cancel()
        if (jamControllerDelegate.isInitialized()) jamController.close()
        _state.value.currentTrack?.takeUnless { exitingApplication || it.isLiveRadio() }?.let { track ->
            preferences.saveLastPlayback(track, currentQueuePlaybackPosition(track))
        }
        audioSettingsPersistJob?.cancel()
        audioSettingsPersistence.flush()
        flushListenSessionBlocking()
        playJob?.cancel()
        modeSwitchJob?.cancel()
        streamRecoveryJob?.cancel()
        alternateModePrefetchJob?.cancel()
        youtubeEngagementJob?.cancel()
        youtubeDislikeJob?.cancel()
        youtubeCommentsJob?.cancel()
        youtubeCommentsPageJob?.cancel()
        youtubeCommentReplyJobs.values.forEach { it.cancel() }
        youtubeCommentReplyJobs.clear()
        youtubeCommentContinuationHistory.clear()
        returnYoutubeDislikeRepository.close()
        youtubeCommentsRepository.close()
        chartsRepository.close()
        cancelBackgroundWarmups()
        orbitArtworkJob?.cancel()
        officialMetadataSignal.close()
        chartEnrichJob?.cancel()
        sleepTimerCollectorJob?.cancel()
        lyricsJob?.cancel()
        lyricsPrefetchJob?.cancel()
        sponsorJob?.cancel()
        artistJob?.cancel()
        artistLoreJob?.cancel()
        radarJob?.cancel()
        radioJob?.cancel()
        if (!exitingApplication) {
            _state.value.currentTrack?.let(::currentQueuePlaybackPosition)?.let(queueEngine::updatePosition)
        }
        player.release()
        replacementSearchJob?.cancel()
        homeFeedJob?.cancel()
        homeAlbumsJob?.cancel()
        homeArtistsJob?.cancel()
        homeResonanceJob?.cancel()
        homeResonanceCommentsJob?.cancel()
        chartsJob?.cancel()
        chartPrefetchJob?.cancel()
        chartMemoryWarmJob?.cancel()
        chartCatalogPrimeJob?.cancel()
        homeSnapshotJob?.cancel()
        musicVideosJob?.cancel()
        videoMetadataJob?.cancel()
        cancelPageMotion()
        motionArtworkJob?.cancel()
        motionArtworkPrefetchJob?.cancel()
        motionArtworkEngine.close()
        if (deArrowRepository.isInitialized()) deArrowRepository.value.close()
        derbisMixJob?.cancel()
        listeningDnaJob?.cancel()
        super.onCleared()
    }

    private var derbisMixJob: Job? = null
    private var listeningDnaJob: Job? = null

    fun setMixFamiliarity(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        if (_state.value.mixFamiliarity == clamped) return
        _state.update { it.copy(mixFamiliarity = clamped) }
    }

    fun clearMixMessage() {
        if (_state.value.mixMessage == null) return
        _state.update { it.copy(mixMessage = null) }
    }

    fun surpriseMe() {
        startDerbisMix(DerbisMixKind.SurpriseMe)
    }

    fun saveActiveMixAsPlaylist(name: String) {
        saveDiscoveryAsPlaylist(name, _state.value.queue)
    }

    fun startDerbisMix(
        kind: DerbisMixKind,
        seedTrack: Track? = null,
        seedQuery: String = "",
        label: String = ""
    ) {
        derbisMixJob?.cancel()
        derbisMixJob = viewModelScope.launch {
            _state.update { it.copy(mixLoading = true, mixMessage = null) }
            try {
                val snapshot = _state.value
                val seed = seedTrack
                    ?: snapshot.currentTrack
                    ?: snapshot.recentListens.firstOrNull()
                    ?: snapshot.mostPlayedTracks.firstOrNull()
                val pool = snapshot.artistExclusions.filterTracks(
                    collectMixPool(kind, seed, seedQuery, snapshot)
                )
                if (pool.isEmpty()) {
                    _state.update { it.copy(mixLoading = false, mixMessage = MIX_UNAVAILABLE_MARKER) }
                    return@launch
                }
                val listens = listeningPulseStore.eventsWindow(MIX_HISTORY_DAYS)
                val avoidRecent = kind == DerbisMixKind.SurpriseMe || kind == DerbisMixKind.Rediscover
                val ranked = withContext(Dispatchers.Default) {
                    val candidates = buildMixCandidates(pool, listens, System.currentTimeMillis())
                    DerbisMixRanker
                        .rank(candidates, snapshot.mixFamiliarity, excludeRecent = avoidRecent)
                        .ifEmpty { DerbisMixRanker.rank(candidates, snapshot.mixFamiliarity) }
                }
                if (ranked.isEmpty()) {
                    _state.update { it.copy(mixLoading = false, mixMessage = MIX_UNAVAILABLE_MARKER) }
                    return@launch
                }
                _state.update {
                    it.copy(
                        mixLoading = false,
                        activeMix = DerbisMixSummary(
                            kind = kind,
                            label = label,
                            seedTrackId = seed?.id.orEmpty(),
                            trackCount = ranked.size
                        )
                    )
                }
                playFrom(ranked, ranked.first(), loopOnCompletion = true)
            } catch (cancelled: CancellationException) {
                _state.update { it.copy(mixLoading = false) }
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Derbis mix build failed")
                _state.update { it.copy(mixLoading = false, mixMessage = MIX_UNAVAILABLE_MARKER) }
            }
        }
    }

    fun saveDiscoveryAsPlaylist(name: String, tracks: List<Track>) {
        val cleanName = name.trim()
        val snapshot = tracks.filter { it.title.isNotBlank() }.take(DerbisMixDefaults.MixSize)
        if (cleanName.isEmpty() || snapshot.isEmpty()) return
        viewModelScope.launch {
            try {
                playlistStore.createWithTracks(cleanName, snapshot)
                loadPlaylists()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Discovery playlist save failed")
            }
        }
    }

    fun playListeningDnaTrack(entry: PulseTrack) {
        val snapshot = _state.value
        val local = (snapshot.recentListens + snapshot.mostPlayedTracks).firstOrNull { candidate ->
            candidate.id.isNotBlank() && candidate.id == entry.trackId
        }
        if (local != null) {
            playFrom(listOf(local), local)
            return
        }
        viewModelScope.launch {
            val resolved = try {
                repository.searchSongMatch(entry.title, entry.artist, snapshot.languageCode)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Listening DNA track resolve failed")
                null
            } ?: return@launch
            playFrom(listOf(resolved), resolved)
        }
    }
    fun openListeningRecap(period: ListeningRecapPeriod = _state.value.listeningRecapPeriod) {
        _state.update { it.copy(showListeningRecap = true, listeningRecapPeriod = period) }
        refreshListeningRecap(period)
    }

    fun openListeningInsights() {
        _state.update { it.copy(showListeningInsights = true) }
    }

    fun closeListeningInsights() {
        if (!_state.value.showListeningInsights) return
        _state.update { it.copy(showListeningInsights = false) }
    }

    fun playListeningInsightsTrack(entry: ListeningInsightsTrack) {
        playListeningRecapTrack(
            TopTrackStat(
                rank = 0,
                trackId = entry.trackId,
                title = entry.title,
                artist = entry.artist,
                album = entry.album,
                thumbnailUrl = entry.artworkUrl,
                plays = entry.plays,
                listenedMs = entry.listenedMs
            )
        )
    }

    fun closeListeningRecap() {
        if (!_state.value.showListeningRecap) return
        _state.update { it.copy(showListeningRecap = false) }
    }

    fun selectListeningRecapPeriod(period: ListeningRecapPeriod) {
        if (_state.value.listeningRecapPeriod == period && _state.value.listeningRecap.hasSignal) return
        val cached = listeningRecapRepository.peekCached(period)
        _state.update { current ->
            current.copy(
                listeningRecapPeriod = period,
                listeningRecap = cached ?: ListeningRecapSummary(period = period),
                listeningRecapLoading = cached == null
            )
        }
        refreshListeningRecap(period)
    }

    fun refreshListeningRecap(period: ListeningRecapPeriod = _state.value.listeningRecapPeriod, force: Boolean = false) {
        listeningRecapJob?.cancel()
        listeningRecapJob = viewModelScope.launch {
            _state.update { it.copy(listeningRecapLoading = true) }
            try {
                val rawRecap = listeningRecapRepository.getRecap(period, force = force)
                val recap = enrichListeningRecapArtists(rawRecap)
                _state.update { current ->
                    if (current.listeningRecapPeriod != period) {
                        current.copy(listeningRecapLoading = false)
                    } else {
                        current.copy(listeningRecap = recap, listeningRecapLoading = false)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Listening recap load failed")
                _state.update { it.copy(listeningRecapLoading = false) }
            }
        }
    }

    private suspend fun enrichListeningRecapArtists(recap: ListeningRecapSummary): ListeningRecapSummary {
        if (recap.topArtists.isEmpty()) return recap
        val enriched = coroutineScope {
            recap.topArtists.map { artist ->
                async(Dispatchers.IO) { resolveRecapArtist(artist) }
            }.awaitAll()
        }
        return recap.copy(topArtists = enriched)
    }

    private suspend fun resolveRecapArtist(artist: TopArtistStat): TopArtistStat {
        val lookupName = artist.lookupName.ifBlank { artist.name }
        return try {
            val hit = if (artist.browseId.isNotBlank()) {
                artistRepository.artistHit(artist.browseId, lookupName)
            } else {
                artistRepository.artistHitFor(artist.name)
            }
            if (hit == null || hit.thumbnailUrl.isBlank()) {
                artist
            } else {
                artist.copy(
                    name = hit.name.ifBlank { artist.name },
                    browseId = hit.browseId.ifBlank { artist.browseId },
                    thumbnailUrl = hit.thumbnailUrl
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.w(error, "Listening recap artist artwork resolve failed for ${artist.name}")
            artist
        }
    }

    fun playListeningRecapTrack(entry: TopTrackStat) {
        val snapshot = _state.value
        val inMemoryCandidate = listOf(
            snapshot.recentListens,
            snapshot.mostPlayedTracks,
            snapshot.favorites,
            snapshot.tracks,
            snapshot.queue,
            snapshot.recentSearches,
            snapshot.forgottenFavorites,
            snapshot.personalOrbitTracks,
            snapshot.quickPickSeeds,
            snapshot.charts,
            snapshot.exploreTracks,
            snapshot.exploreFreshTracks
        ).asSequence().flatten().firstOrNull { candidate ->
            candidate.id.isNotBlank() && candidate.id == entry.trackId
        }
        if (inMemoryCandidate != null) {
            playFrom(listOf(inMemoryCandidate), inMemoryCandidate)
            return
        }
        val downloaded = snapshot.downloads.firstOrNull { it.trackId == entry.trackId }
        if (downloaded != null) {
            playDownloaded(downloaded)
            return
        }
        viewModelScope.launch {
            if (entry.trackId.isNotBlank()) {
                val dbTrack = try {
                    withContext(Dispatchers.IO) {
                        database.listenEventsDao()
                            .findLatestByTrackId(entry.trackId)
                            ?.toTrack()
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Timber.w(error, "Listening recap DB lookup failed")
                    null
                }
                if (dbTrack != null) {
                    playFrom(listOf(dbTrack), dbTrack)
                    return@launch
                }
            }
            val resolved = try {
                repository.searchSongMatch(entry.title, entry.artist, snapshot.languageCode)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Listening recap track resolve failed")
                null
            }
            if (resolved != null) {
                playFrom(listOf(resolved), resolved)
            }
        }
    }

    fun openYourSound() {
        _state.update { it.copy(showYourSound = true) }
        refreshListeningDna(_state.value.listeningDnaPeriod)
    }

    fun closeYourSound() {
        if (!_state.value.showYourSound) return
        _state.update { it.copy(showYourSound = false) }
    }

    fun selectListeningDnaPeriod(period: ListeningDnaPeriod) {
        if (_state.value.listeningDnaPeriod == period && _state.value.listeningDna.hasSignal) return
        _state.update { it.copy(listeningDnaPeriod = period) }
        refreshListeningDna(period)
    }

    private fun refreshListeningDna(period: ListeningDnaPeriod) {
        listeningDnaJob?.cancel()
        listeningDnaJob = viewModelScope.launch {
            _state.update { it.copy(listeningDnaLoading = true) }
            try {
                val events = listeningPulseStore.eventsWindow()
                val zoneOffsetMs = TimeZone.getDefault().getOffset(System.currentTimeMillis()).toLong()
                val lifetime = if (period == ListeningDnaPeriod.AllTime) {
                    listeningPulseStore.lifetime()
                } else {
                    null
                }
                val dna = withContext(Dispatchers.Default) {
                    if (lifetime != null) {
                        ListeningDnaEngine.buildAllTime(lifetime, events, zoneOffsetMs = zoneOffsetMs)
                    } else {
                        ListeningDnaEngine.build(events, period, zoneOffsetMs = zoneOffsetMs)
                    }
                }
                _state.update { current ->
                    if (current.listeningDnaPeriod != period) {
                        current.copy(listeningDnaLoading = false)
                    } else {
                        current.copy(listeningDna = dna, listeningDnaLoading = false)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Listening DNA build failed")
                _state.update { it.copy(listeningDnaLoading = false) }
            }
        }
    }

    private suspend fun collectMixPool(
        kind: DerbisMixKind,
        seed: Track?,
        seedQuery: String,
        snapshot: DerbisUiState
    ): List<Track> {
        val languageCode = snapshot.languageCode
        return when (kind) {
            DerbisMixKind.SimilarTrack, DerbisMixKind.Personalized ->
                seed?.let { repository.radio(it, languageCode, MIX_RADIO_LIMIT) }.orEmpty()

            DerbisMixKind.SimilarArtist -> {
                val artist = seedQuery.trim().ifEmpty { seed?.artist.orEmpty() }.trim()
                if (artist.isEmpty()) {
                    emptyList()
                } else {
                    val fromRadio = seed?.let { repository.radio(it, languageCode, MIX_RADIO_LIMIT) }.orEmpty()
                    fromRadio + repository.search(artist, MIX_SEARCH_LIMIT, languageCode)
                }
            }

            DerbisMixKind.Genre -> {
                val query = seedQuery.trim()
                if (query.isEmpty()) {
                    emptyList()
                } else {
                    repository.search(query, MIX_SEARCH_LIMIT, languageCode)
                }
            }

            DerbisMixKind.Rediscover -> {
                val recentKeys = snapshot.recentListens.mapTo(HashSet()) { mixTrackKey(it) }
                listeningPulseStore.mostPlayedTracks(days = MIX_HISTORY_DAYS, limit = MIX_SEARCH_LIMIT)
                    .filterNot { mixTrackKey(it) in recentKeys }
            }

            DerbisMixKind.CurrentRotation ->
                snapshot.mostPlayedTracks + snapshot.recentListens

            DerbisMixKind.SurpriseMe -> {
                val anchors = (snapshot.mostPlayedTracks + snapshot.recentListens)
                    .distinctBy { mixTrackKey(it) }
                    .take(MIX_SURPRISE_ANCHORS)
                val radio = ArrayList<Track>(MIX_RADIO_LIMIT * MIX_SURPRISE_ANCHORS)
                for (anchor in anchors) {
                    radio.addAll(repository.radio(anchor, languageCode, MIX_RADIO_LIMIT))
                }
                radio + snapshot.exploreFreshTracks + snapshot.homeResonanceTracks
            }
        }
    }
}

internal enum class JamSimilarSongAction {
    SelectExisting,
    AddThenSelect,
    AddOnly,
    Reject
}

internal fun jamSimilarSongAction(jam: JamUiState, existingIndex: Int): JamSimilarSongAction = when {
    jam.canControlPlayback && existingIndex >= 0 -> JamSimilarSongAction.SelectExisting
    jam.canControlPlayback && jam.canAddTracks -> JamSimilarSongAction.AddThenSelect
    jam.canAddTracks -> JamSimilarSongAction.AddOnly
    else -> JamSimilarSongAction.Reject
}

internal fun playbackIdentity(track: Track): String = DerbisPersonalOrbit.identityKey(track)

internal fun playbackTrackAfterQueueSync(current: Track?, queued: Track?): Track? {
    if (queued == null) return null
    return current?.takeIf {
        playbackQueueIdentity(it) == playbackQueueIdentity(queued) && it.streamUrl.isNotBlank()
    } ?: queued
}

internal fun playbackPositionForExit(
    playerPositionMs: Long?,
    pendingSeekMs: Long,
    selectedPositionMs: Long = 0L,
    isResolving: Boolean = false
): Long = when {
    isResolving || playerPositionMs == null ->
        pendingSeekMs.takeIf { it > 0L } ?: selectedPositionMs.coerceAtLeast(0L)
    else -> playerPositionMs.takeIf { it > 0L } ?: pendingSeekMs.coerceAtLeast(0L)
}

internal fun canTerminateProcessForExit(downloadStates: List<WorkInfo.State>): Boolean =
    downloadStates.all { it.isFinished }

private val YOUTUBE_PLAYABLE_VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")

private const val LOCAL_LIBRARY_SEARCH_CANDIDATE_LIMIT = 4_000
private const val MAX_UNAVAILABLE_LOCAL_SKIPS = 8
private const val COLLECTION_SKIP_WINDOW_MS = 60_000L

internal fun queueSpaceDisplayName(space: QueueSpaceSummary?, strings: DerbisStrings): String =
    space?.name?.trim()?.takeIf { it.isNotEmpty() } ?: strings.queueSpaceDefaultName

internal fun duplicatedQueueSpaceName(name: String): String = "$name 2"

internal fun youtubePlayableTrack(track: Track, preferVideo: Boolean = false): Track? {
    val counterpart = track.counterpartVideoId.trim().takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches).orEmpty()
    val fromUrl = youtubeVideoId(track.videoUrl).trim().takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches).orEmpty()
    val fromIdUrl = youtubeVideoId(track.id).trim().takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches).orEmpty()
    val rawId = track.id.trim().takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches).orEmpty()
    val storedAudio = track.audioVideoId.trim().takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches).orEmpty()
    val cachedVideoId = if (track.id.startsWith("spotify:")) {
        com.yasuda.derbis.data.spotify.SpotifyYouTubeMatchCache.get().get(track.id)?.videoId?.trim()?.takeIf(YOUTUBE_PLAYABLE_VIDEO_ID::matches).orEmpty()
    } else ""
    val regular = sequenceOf(storedAudio, fromIdUrl, rawId, fromUrl, cachedVideoId)
        .firstOrNull(String::isNotBlank)
        .orEmpty()
    val type = track.videoType.uppercase()
    val videoTyped = type.contains("OMV") || type.contains("UGC")
    val videoId = when {
        !preferVideo -> regular.ifBlank { counterpart }
        type.contains("ATV") -> counterpart
        videoTyped -> fromUrl.ifBlank { regular }
        counterpart.isNotBlank() -> counterpart
        else -> ""
    }
    if (videoId.isBlank()) return null
    if (preferVideo && videoId == regular && !videoTyped) return null
    return track.copy(
        videoUrl = "https://www.youtube.com/watch?v=$videoId",
        audioVideoId = regular
    )
}


private val YOUTUBE_ENGAGEMENT_VIDEO_ID = YOUTUBE_PLAYABLE_VIDEO_ID

internal fun youtubeEngagementVideoId(track: Track): String {
    val selectedVideoId = PlaybackSourceIdentity.sourceVideoId(track)
    val youtubeBacked = isYoutubeBackedTrack(track)
    if (
        youtubeBacked &&
        YoutubeMusicVideoType.isVideo(track.videoType) &&
        YOUTUBE_ENGAGEMENT_VIDEO_ID.matches(selectedVideoId)
    ) {
        return selectedVideoId
    }
    if (youtubeBacked) {
        val audioVideoId = track.audioVideoId.trim()
        val counterpart = track.counterpartVideoId.trim()
        val confirmedAudioPair =
            YOUTUBE_ENGAGEMENT_VIDEO_ID.matches(audioVideoId) &&
                selectedVideoId == audioVideoId
        if (
            confirmedAudioPair &&
            YOUTUBE_ENGAGEMENT_VIDEO_ID.matches(counterpart) &&
            counterpart != audioVideoId
        ) {
            return counterpart
        }
    }
    if (youtubeBacked && YOUTUBE_ENGAGEMENT_VIDEO_ID.matches(selectedVideoId)) {
        return selectedVideoId
    }
    val urlVideoId = youtubeVideoId(track.videoUrl).trim()
    if (YOUTUBE_ENGAGEMENT_VIDEO_ID.matches(urlVideoId)) return urlVideoId

    val idUrlVideoId = youtubeVideoId(track.id).trim()
    if (YOUTUBE_ENGAGEMENT_VIDEO_ID.matches(idUrlVideoId)) return idUrlVideoId

    if (!youtubeBacked) return ""
    return sequenceOf(track.counterpartVideoId, track.id)
        .map(String::trim)
        .firstOrNull(YOUTUBE_ENGAGEMENT_VIDEO_ID::matches)
        .orEmpty()
}


internal const val MAX_LIVE_CHAT_ITEMS = 500
internal const val LIVE_CHAT_POLL_INTERVAL_MS = 2_000L
internal const val MAX_LIVE_CHAT_POLL_INTERVAL_MS = 60_000L
internal const val MAX_YOUTUBE_COMMENT_CONTINUATIONS = 512

internal fun youtubeLiveChatPollIntervalMs(serverDelayMs: Long): Long =
    serverDelayMs.coerceIn(LIVE_CHAT_POLL_INTERVAL_MS, MAX_LIVE_CHAT_POLL_INTERVAL_MS)

internal fun nextYoutubeCommentsToken(
    requestedToken: String,
    candidateToken: String,
    successfulTokens: Set<String>
): String {
    val requested = requestedToken.trim()
    val candidate = candidateToken.trim()
    if (candidate.isBlank() || candidate == requested || candidate in successfulTokens) return ""
    return candidate
}

internal fun isYoutubeCommentsRequestCurrent(
    videoId: String,
    generation: Long,
    currentGeneration: Long,
    state: DerbisUiState
): Boolean = generation == currentGeneration && state.youtubeEngagement.videoId == videoId

internal fun DerbisUiState.withYoutubeCommentsResultIfCurrent(
    videoId: String,
    generation: Long,
    currentGeneration: Long,
    result: YoutubeCommentsResult
): DerbisUiState {
    if (!isYoutubeCommentsRequestCurrent(videoId, generation, currentGeneration, this)) return this
    val visible = youtubeEngagement.comments.visible
    val comments = when (result) {
        is YoutubeCommentsResult.Available -> YoutubeCommentsState(
            videoId = videoId,
            visible = visible,
            loaded = true,
            loading = false,
            loadingMore = false,
            disabled = result.page.commentsDisabled,
            countText = result.page.countText,
            items = result.page.items.distinctBy(YoutubeComment::id),
            nextToken = result.page.nextToken,
            nextPageUrl = result.page.nextPageUrl,
            nextPollDelayMs = result.page.nextPollDelayMs,
            liveChat = result.page.liveChat,
            error = null
        )
        YoutubeCommentsResult.Disabled -> YoutubeCommentsState(
            videoId = videoId,
            visible = visible,
            loaded = true,
            loading = false,
            disabled = true
        )
        is YoutubeCommentsResult.Failed -> youtubeEngagement.comments.copy(
            videoId = videoId,
            loading = false,
            loaded = false,
            error = "unavailable"
        )
    }
    return copy(youtubeEngagement = youtubeEngagement.copy(comments = comments))
}

internal fun CoroutineScope.replaceHomeResonanceCommentsJob(
    currentJob: Job?,
    block: suspend CoroutineScope.() -> Unit
): Job {
    currentJob?.cancel()
    return launch(Dispatchers.IO, block = block)
}

internal fun homeResonanceCommentVideoIds(tracks: List<Track>): List<String> = tracks.asSequence()
    .map(Track::id)
    .filter { it.length == 11 }
    .distinct()
    .toList()

internal fun homeResonanceCommentsToRefresh(
    tracks: List<Track>,
    comments: Map<String, ResonanceCommentSnippet>,
    nowMs: Long,
    ttlMs: Long
): List<Track> = tracks.asSequence()
    .filter { it.id.length == 11 }
    .distinctBy(Track::id)
    .filter { track ->
        val updatedAtMs = comments[track.id]?.updatedAtMs ?: 0L
        val ageMs = nowMs - updatedAtMs
        updatedAtMs <= 0L || ageMs < 0L || ageMs >= ttlMs
    }
    .toList()

internal fun DerbisUiState.withHomeResonanceComment(
    requestVideoIds: List<String>,
    videoId: String,
    transform: (ResonanceCommentSnippet?) -> ResonanceCommentSnippet
): DerbisUiState {
    if (requestVideoIds != homeResonanceCommentVideoIds(homeResonanceTracks) || videoId !in requestVideoIds) {
        return this
    }
    val comments = LinkedHashMap(resonanceCommentsForTracks(homeResonanceTracks, homeResonanceComments))
    comments[videoId] = transform(comments[videoId])
    return copy(homeResonanceComments = resonanceCommentsForTracks(homeResonanceTracks, comments))
}

internal fun isCurrentLyricsRequest(
    requestGeneration: Long,
    currentGeneration: Long,
    requestedTrackIdentity: String,
    currentTrackIdentity: String?
): Boolean = requestGeneration == currentGeneration && requestedTrackIdentity == currentTrackIdentity

private fun isYoutubeBackedTrack(track: Track): Boolean {
    val sourceMarker = "${track.source} ${track.metadataProvider}".lowercase()
    return sourceMarker.contains("youtube") ||
        track.videoType.isNotBlank() ||
        track.videoUrl.contains("youtube.com", ignoreCase = true) ||
        track.videoUrl.contains("youtu.be", ignoreCase = true)
}

private fun youtubeVideoId(url: String): String {
    if (url.isBlank()) return ""
    val patterns = listOf(
        Regex("[?&]v=([^&?/]+)"),
        Regex("youtu\\.be/([^?&/]+)"),
        Regex("/shorts/([^?&/]+)"),
        Regex("/embed/([^?&/]+)")
    )
    return patterns.firstNotNullOfOrNull { pattern ->
        pattern.find(url)?.groupValues?.getOrNull(1)
    }.orEmpty()
}
