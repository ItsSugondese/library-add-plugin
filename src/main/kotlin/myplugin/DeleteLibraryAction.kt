package org.example.myplugin

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.module.Module
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ModuleRootManager
import com.intellij.openapi.roots.OrderRootType
import com.intellij.openapi.roots.libraries.LibraryTablesRegistrar
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile

class DeleteLibraryAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project: Project? = e.project
        val file: VirtualFile? = e.getData(com.intellij.openapi.actionSystem.CommonDataKeys.VIRTUAL_FILE)

        if (project != null && file != null) {
            if (file == project.baseDir) {
                // Trigger automated right-click on project root
                deleteDuplicateLibrary(project)
            }
        }
    }

    private fun deleteDuplicateLibrary(project: Project) {
        val libraryTable = LibraryTablesRegistrar.getInstance().getLibraryTable(project)

        val modules = ModuleManager.getInstance(project).modules
        val module: Module = modules.first() // or pick by name

        val libraries = libraryTable.libraries.toList() // make a copy

        ApplicationManager.getApplication().runWriteAction {
            for (library in libraries) {
                if (library.name?.endsWith(")") == true) {
                    libraryTable.removeLibrary(library)
                }
            }
        }


    }
}