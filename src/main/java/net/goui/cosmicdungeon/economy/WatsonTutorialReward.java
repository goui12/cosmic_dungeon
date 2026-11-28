package net.goui.cosmicdungeon.economy;

import java.util.UUID;

/** One lifetime entitlement per owner and Watson ending. Its receipt stores the amount paid so far. */
record WatsonTutorialReward(UUID owner, boolean success) {
    private static final String SUCCESS = "watson_tutorial_success|";
    private static final String FAILURE = "watson_tutorial_failure|";

    long amount() {
        return success ? 1000 : 10;
    }

    String key() {
        return (success ? SUCCESS : FAILURE) + owner;
    }

    static WatsonTutorialReward fromKey(String key) {
        boolean success = key.startsWith(SUCCESS);
        if (!success && !key.startsWith(FAILURE)) return null;
        var owner = UUID.fromString(key.substring((success ? SUCCESS : FAILURE).length()));
        var reward = new WatsonTutorialReward(owner, success);
        if (!key.equals(reward.key())) throw new IllegalArgumentException("Invalid Watson tutorial receipt owner");
        return reward;
    }
}
