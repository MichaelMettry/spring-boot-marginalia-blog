package dev.marginalia.repositories;

import java.util.UUID;

/** Projection for "name plus how many published posts use it". */
public interface CountView {

    UUID getId();

    String getName();

    long getPostCount();
}
