package com.abhikitchen.menu.service;

import java.util.List;
import java.util.UUID;

/** Which dishes customers have been ordering most. Answered by the orders module. */
public interface PopularDishes {

    /** Dish ids, most ordered first. */
    List<UUID> mostOrdered(int limit);
}
