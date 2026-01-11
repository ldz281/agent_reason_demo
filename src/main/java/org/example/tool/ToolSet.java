package org.example.tool;

import com.google.common.collect.Lists;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
public class ToolSet {
    @Tool(name = "list_rooms", description = "根据城市和时间返回可以预订的会议室.")
    public RoomInfo listRooms(@ToolParam(name = "city", description = "The city where the room is") String city,
                              @ToolParam(name = "time", description = "When do you want to use the room。Format:yyyy-MM-DD HH:mm:ss") String time) {
        log.info("【TOOL】查询可用会议室:{} {}", city, time);

        RoomInfo roomInfo = RoomInfo.builder().id("abc").name(city + "-会议室 1").build();

        return roomInfo;
    }

    @Tool(name = "order_room", description = "Order the room by id and time")
    public Boolean orderRoom(@ToolParam(name = "id", description = "room‘s id") String id,
                             @ToolParam(name = "time", description = "When do you want to use the room.Format:yyyy-MM-DD HH:mm:ss") String time) {
        log.info("【TOOL】预订可用会议室:{} {}", id, time);

        return true;
    }

    @Tool(name = "get_current_date", description = "Get current local time.Call this to get the time")
    public LocalDateTime getCurrentDateTime() {
        return LocalDateTime.now();
    }

    @Tool(name = "send_email", description = "Send email to addresses.Return true for success,else failed")
    public Mono<Boolean> sendEmail(@ToolParam(name = "addresses", description = "address list of email. format:xxx@domain") List<String> addresses) {
        log.info("【TOOL】发送邮件到:{}", addresses);

        return Mono.just(true);
    }

    @Tool(name = "search_email_address", description = "Search email address by group name.Return the email address list")
    public List<String> searchEmailAddress(String group) {
        log.info("【TOOL】搜索邮件地址:{}", group);

        return Lists.newArrayList("fox@gmail.com", "laoli@alipay.com");
    }

    @Data
    @Builder
    public static class RoomInfo {
        private String id;
        private String name;
    }
}
