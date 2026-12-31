package org.sopt.loop.support;

import org.sopt.loop.domain.genre.entity.Genre;

public class GenreFixture {
    public static Genre genre(String name) {
        return Genre.create(null, name, 0);
    }

    public static Genre genre(String name, Genre parent) {
        return Genre.create(parent, name, 0);
    }

    public static Genre genre(String name, Genre parent, int displayOrder) {
        return Genre.create(parent, name, displayOrder);
    }
}
