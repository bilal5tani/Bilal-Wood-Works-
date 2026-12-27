package com.bilal.woodworks.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Home : AppRoute
    @Serializable data class NewDesign(val orderId: String? = null) : AppRoute
    @Serializable data class Workspace(val designId: String, val mode: String = "pro_3d") : AppRoute
    @Serializable data class Editor3D(val designId: String) : AppRoute
    @Serializable data class ScratchStudio(val designId: String) : AppRoute
    @Serializable data class SectionEdit(val designId: String) : AppRoute
    @Serializable data class MaterialCost(val designId: String) : AppRoute
    @Serializable data class CuttingLayout(val designId: String) : AppRoute
    @Serializable data class QuotationPreview(val designId: String) : AppRoute
    @Serializable data class ClientsOrders(val initialTab: String? = null) : AppRoute
    @Serializable data class ClientDetail(val clientId: String) : AppRoute
    @Serializable data object Rates : AppRoute
    @Serializable data object SettingsRates : AppRoute
    @Serializable data class More(val section: String? = null) : AppRoute
    @Serializable data object PendingQuotes : AppRoute
    @Serializable data class PhotoDesign(val orderId: String? = null) : AppRoute
    @Serializable data class ArView(val designId: String) : AppRoute
    @Serializable data class ProductTemplates(val productTypeName: String, val orderId: String? = null) : AppRoute
    @Serializable data class SimpleClientStudio(val designId: String) : AppRoute
}
