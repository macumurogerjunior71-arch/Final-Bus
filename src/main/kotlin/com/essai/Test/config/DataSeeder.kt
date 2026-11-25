package com.essai.Test.config

import com.essai.Test.entity.*
import com.essai.Test.repository.RouteRepository
import com.essai.Test.repository.TripRepository
import com.essai.Test.repository.UserRepository
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Configuration
class DataSeeder {

    @Bean
    fun seedData(
        users: UserRepository,
        routes: RouteRepository,
        trips: TripRepository,
        encoder: PasswordEncoder,
    ) = CommandLineRunner {
        // Routes and users only on an empty table; trips per day, so restarts never duplicate data.
        if (routes.count() == 0L) {
            for (from in City.entries) for (to in City.entries) if (from != to) routes.save(Route(origin = from, destination = to))
        }

        // Every start tops up today + the next 5 days: a day that has no trips yet gets the full timetable.
        val zone = ZoneId.of("Africa/Bujumbura")
        val today = LocalDate.now(zone)
        // Sample fares in BIF, same price in both directions.
        val prices = mapOf(
            setOf(City.BUJUMBURA, City.NGOZI) to 12_000L,
            setOf(City.BUJUMBURA, City.RUMONGE) to 6_000L,
            setOf(City.NGOZI, City.RUMONGE) to 15_000L,
        )
        val departures = listOf(LocalTime.of(6, 0), LocalTime.of(9, 30), LocalTime.of(13, 0), LocalTime.of(16, 0), LocalTime.of(19, 0))
        val allRoutes = routes.findAll()
        for (day in (0L..5L).map(today::plusDays)) {
            val start = day.atStartOfDay(zone).toInstant()
            if (trips.search(start, day.plusDays(1).atStartOfDay(zone).toInstant(), null, null).isNotEmpty()) continue
            trips.saveAll(allRoutes.flatMap { route ->
                departures.map { time ->
                    Trip(
                        route = route,
                        departureTime = day.atTime(time).atZone(zone).toInstant(),
                        price = prices.getValue(setOf(route.origin, route.destination)),
                        totalSeats = 30,
                    )
                }
            })
        }

        if (users.count() == 0L) {
            // Dev-only accounts with a known password: change or remove before real users exist.
            users.saveAll(
                listOf(
                    User(name = "Passenger Demo", phone = "+25779000001", passwordHash = encoder.encode("password123")!!, role = Role.PASSENGER),
                    User(name = "Controller Demo", phone = "+25779000002", passwordHash = encoder.encode("password123")!!, role = Role.CONTROLLER),
                    User(name = "Admin Demo", phone = "+25779000003", passwordHash = encoder.encode("password123")!!, role = Role.ADMIN),
                )
            )
        }
    }
}
