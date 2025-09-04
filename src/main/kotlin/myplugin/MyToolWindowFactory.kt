package org.example.myplugin

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import javax.swing.JButton
import javax.swing.JPanel

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.ex.ActionUtil
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import java.awt.Component
import javax.swing.Box
import javax.swing.BoxLayout

fun triggerAddLibraryAction(project: Project) {
    val action = ActionManager.getInstance().getAction("com.example.myplugin.AddLibraryAction")

    val dataContext = SimpleDataContext.builder()
        .add(CommonDataKeys.PROJECT, project)
        .add(CommonDataKeys.VIRTUAL_FILE, project.baseDir)
        .build()

    ActionUtil.invokeAction(
        action,
        dataContext,
        ActionPlaces.PROJECT_VIEW_POPUP,
        null, // InputEvent
        null  // onDone Runnable
    )
}

fun triggerDeleteLibraryAction(project: Project) {
    val action = ActionManager.getInstance().getAction("com.example.myplugin.DeleteLibraryAction")

    val dataContext = SimpleDataContext.builder()
        .add(CommonDataKeys.PROJECT, project)
        .add(CommonDataKeys.VIRTUAL_FILE, project.baseDir)
        .build()

    ActionUtil.invokeAction(
        action,
        dataContext,
        ActionPlaces.PROJECT_VIEW_POPUP,
        null, // InputEvent
        null  // onDone Runnable
    )
}




class MyToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = JPanel()
        panel.layout = BoxLayout(panel, BoxLayout.Y_AXIS) // Vertical layout

        val addButton = JButton("Add Library")
        addButton.alignmentX = Component.CENTER_ALIGNMENT
        addButton.addActionListener {
            triggerAddLibraryAction(project)
        }

        val deleteButton = JButton("Delete Library")
        deleteButton.alignmentX = Component.CENTER_ALIGNMENT
        deleteButton.addActionListener {
            triggerDeleteLibraryAction(project) // Implement this function
        }

        panel.add(addButton)
        panel.add(Box.createVerticalStrut(10)) // Spacing between buttons
        panel.add(deleteButton)

        val content = toolWindow.contentManager.factory.createContent(panel, "", false)
        toolWindow.contentManager.addContent(content)
    }

}

