package com.tictactoe.arena.dto;

import com.tictactoe.arena.entity.PlayerStatistics;
import com.tictactoe.arena.model.GameMode;

import java.util.EnumMap;
import java.util.Map;

/**
 * Full scoreboard payload: overall totals plus a breakdown per game mode.
 */
public class StatisticsResponse {

    private StatisticsRowResponse overall;
    private Map<GameMode, StatisticsRowResponse> byMode;

    public static StatisticsResponse of(PlayerStatistics overall,
                                        PlayerStatistics pvp,
                                        PlayerStatistics pvc) {
        StatisticsResponse response = new StatisticsResponse();
        response.overall = StatisticsRowResponse.from(overall);
        response.byMode = new EnumMap<>(GameMode.class);
        response.byMode.put(GameMode.PLAYER_VS_PLAYER, StatisticsRowResponse.from(pvp));
        response.byMode.put(GameMode.PLAYER_VS_COMPUTER, StatisticsRowResponse.from(pvc));
        return response;
    }

    public StatisticsRowResponse getOverall() {
        return overall;
    }

    public Map<GameMode, StatisticsRowResponse> getByMode() {
        return byMode;
    }
}
