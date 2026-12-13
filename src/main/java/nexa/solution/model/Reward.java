package nexa.solution.model;

import java.util.List;
import java.util.Map;

public record Reward(
        String id,
        int slot,
        RewardType type,
        long requiredMinutes,
        String conditionPermission,
        String conditionPlaceholder,
        String conditionEquals,
        double vaultMoney,
        List<String> commands,
        Map<RewardState, StateVisual> states
) {
}
