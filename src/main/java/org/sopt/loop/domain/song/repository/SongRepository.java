package org.sopt.loop.domain.song.repository;

import org.sopt.loop.domain.song.entity.Song;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SongRepository extends JpaRepository<Song, Long> {}
