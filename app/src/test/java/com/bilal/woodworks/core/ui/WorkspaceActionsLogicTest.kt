package com.bilal.woodworks.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WorkspaceActionsLogicTest {

    @Test
    fun `resolveWorkspaceActions returns exact canonical order when all supported`() {
        val actions = resolveWorkspaceActions(
            isArSupported = true,
            hasSnapshot = true,
            hasAssembly = true,
            hasClientView = true
        )
        assertEquals(
            listOf(
                WorkspaceAction.COST,
                WorkspaceAction.CUTTING,
                WorkspaceAction.QUOTE_PDF,
                WorkspaceAction.AR,
                WorkspaceAction.SNAPSHOT,
                WorkspaceAction.ASSEMBLY,
                WorkspaceAction.CLIENT_VIEW
            ),
            actions
        )
    }

    @Test
    fun `resolveWorkspaceActions hides AR when ARCore is unsupported`() {
        val actions = resolveWorkspaceActions(isArSupported = false)
        assertFalse(actions.contains(WorkspaceAction.AR))
        assertEquals(
            listOf(
                WorkspaceAction.COST,
                WorkspaceAction.CUTTING,
                WorkspaceAction.QUOTE_PDF,
                WorkspaceAction.SNAPSHOT,
                WorkspaceAction.ASSEMBLY,
                WorkspaceAction.CLIENT_VIEW
            ),
            actions
        )
    }

    @Test
    fun `resolveWorkspaceActions omits unavailable optional callbacks while preserving order`() {
        val actions = resolveWorkspaceActions(
            isArSupported = false,
            hasSnapshot = true,
            hasAssembly = false,
            hasClientView = true
        )
        assertEquals(
            listOf(
                WorkspaceAction.COST,
                WorkspaceAction.CUTTING,
                WorkspaceAction.QUOTE_PDF,
                WorkspaceAction.SNAPSHOT,
                WorkspaceAction.CLIENT_VIEW
            ),
            actions
        )
    }
}
