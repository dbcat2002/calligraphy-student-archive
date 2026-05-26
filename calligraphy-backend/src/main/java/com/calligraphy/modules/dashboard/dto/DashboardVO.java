package com.calligraphy.modules.dashboard.dto;

import java.util.List;
import lombok.Data;

@Data
public class DashboardVO {
    private Long activeStudents;
    private Long weeklyNew;
    private Long pendingTransfers;
    private Long weeklyDeals;
    private String weeklyDealDetail;
    private List<TeamDistribution> teamDistribution;
    private TransferFunnel transferFunnel;
    private List<RecentActivity> recentActivities;

    @Data
    public static class TeamDistribution {
        private String stage;
        private Long total;
        private Long active;
    }

    @Data
    public static class TransferFunnel {
        private Long initiated;
        private Long submitted;
        private Long accepted;
        private Long rejected;
        private Long cancelled;
        private Double acceptRate;
        private Double rejectRate;
    }

    @Data
    public static class RecentActivity {
        private String time;
        private String title;
        private String desc;
        private String type;
    }
}
