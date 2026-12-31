package org.sopt.loop.domain.genre.repository;

import org.sopt.loop.domain.genre.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenreRepository extends JpaRepository<Genre, Long> {}
