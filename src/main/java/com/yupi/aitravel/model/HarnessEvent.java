package com.yupi.aitravel.model;

/** Agent Harness 在一次任务中暴露给前端的可观测事件。 */
public record HarnessEvent(String type, String stage, String message, long timestamp) {

    public static HarnessEvent of(String type, String stage, String message) {
        return new HarnessEvent(type, stage, message, System.currentTimeMillis());
    }
}
