package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SonataDao {

    // Favorites
    @Query("SELECT trackId FROM favorites ORDER BY addedAtMs DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE trackId = :trackId")
    suspend fun removeFavorite(trackId: String)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC, addedAtMs ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :id")
    suspend fun updatePlaylist(id: Long, name: String, description: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPositionInPlaylist(playlistId: Long): Int

    // Play history & stats
    @Query("SELECT * FROM play_history ORDER BY playedAtMs DESC")
    fun observePlayHistory(): Flow<List<PlayHistoryEntity>>

    @Insert
    suspend fun insertPlayHistory(entry: PlayHistoryEntity)

    @Query("DELETE FROM play_history")
    suspend fun clearPlayHistory()

    // Imported tracks (SAF URIs)
    @Query("SELECT * FROM imported_tracks ORDER BY addedAtMs DESC")
    fun observeImportedTracks(): Flow<List<ImportedTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertImportedTrack(entity: ImportedTrackEntity)

    @Query("DELETE FROM imported_tracks WHERE id = :id")
    suspend fun deleteImportedTrack(id: String)
}
