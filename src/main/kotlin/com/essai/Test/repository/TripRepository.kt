package com.essai.Test.repository

import com.essai.Test.entity.City
import com.essai.Test.entity.Trip
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface TripRepository : JpaRepository<Trip, Long> {

    /** Trips leaving in [start, end), optionally on one route, earliest first. */
    @Query(
        """select t from Trip t join fetch t.route r
           where t.departureTime >= :start and t.departureTime < :end
             and (:origin is null or r.origin = :origin)
             and (:destination is null or r.destination = :destination)
           order by t.departureTime"""
    )
    fun search(start: Instant, end: Instant, origin: City?, destination: City?): List<Trip>
}
