package com.example.vkservice.routes;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class VkApiRoutes extends RouteBuilder {

    @Override
    public void configure() {
        // Получение информации о пользователе
        from("direct:vk-users-get")
                .routeId("vk-users-get")
                .setHeader("CamelHttpMethod", constant("GET"))
                .toD("https://api.vk.com/method/users.get"
                        + "?access_token=${header.vk_service_token}"
                        + "&user_ids=${header.user_id}"
                        + "&fields=first_name,last_name"
                        + "&v=5.131");

        // Проверка членства в группе
        from("direct:vk-groups-isMember")
                .routeId("vk-groups-isMember")
                .setHeader("CamelHttpMethod", constant("GET"))
                .toD("https://api.vk.com/method/groups.isMember"
                        + "?access_token=${header.vk_service_token}"
                        + "&group_id=${header.group_id}"
                        + "&user_id=${header.user_id}"
                        + "&extended=1" // вернёт объект с полем member
                        + "&v=5.131");
    }
}


