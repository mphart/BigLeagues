package com.bigleagues.league.model;

/**
 * Data model representing a specific text-based rule in a league's rule book.
 * Each rule has a title, a detailed description, and a category for organization.
 */
public class LeagueRuleText {
    /** The title or name of the rule. */
    public final String title;
    /** The detailed explanation or body of the rule. */
    public final String description;
    /** The category the rule belongs to (e.g., "Gameplay", "Conduct"). */
    public final String category;

    /**
     * Constructs a new LeagueRuleText object.
     * @param title The rule title.
     * @param description The rule description.
     * @param category The rule category.
     */
    public LeagueRuleText(
            String title,
            String description,
            String category
    ) {
        this.title = title;
        this.description = description;
        this.category = category;
    }

}