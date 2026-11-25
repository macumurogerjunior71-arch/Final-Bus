package com.essai.Test.repository

import com.essai.Test.entity.Route
import org.springframework.data.jpa.repository.JpaRepository

interface RouteRepository : JpaRepository<Route, Long>
