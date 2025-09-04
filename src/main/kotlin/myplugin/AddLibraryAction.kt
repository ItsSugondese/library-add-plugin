package org.example.myplugin

import com.intellij.ide.projectView.ProjectView
import com.intellij.ide.projectView.impl.nodes.PsiFileNode
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.module.Module
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ModuleRootManager
import com.intellij.openapi.roots.OrderRootType
import com.intellij.openapi.roots.libraries.LibraryTablesRegistrar
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.vfs.VfsUtil
import java.io.File
import javax.swing.JTree
import javax.swing.tree.DefaultMutableTreeNode
import javax.swing.tree.TreePath


class AddLibraryAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project: Project? = e.project
        val file: VirtualFile? = e.getData(com.intellij.openapi.actionSystem.CommonDataKeys.VIRTUAL_FILE)

        if (project != null && file != null) {
            if (file == project.baseDir) {
                // Trigger automated right-click on project root
                addLibraryInLibFolder(project)
            } else {
                // For non-root files, you could still show your custom message
                // or implement similar automation for other files
            }
        }
    }

    private fun addLibraryInLibFolder(project: Project) {
        val projectView = ProjectView.getInstance(project)
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Project")

        toolWindow?.activate {
            ApplicationManager.getApplication().invokeLater {
                val pane = projectView.currentProjectViewPane
                val tree = pane?.tree

                if (tree != null) {
                    // First expand the root
                    val rootNode = tree.model.root as DefaultMutableTreeNode
                    val rootPath = TreePath(rootNode.path)
                    tree.expandPath(rootPath)

                    ApplicationManager.getApplication().invokeLater {
                        // Find the project name folder (usually first child of root)
                        val projectNameNode = findProjectNameNode(tree, rootNode, project.name)
                        if (projectNameNode != null) {
                            val projectNamePath = TreePath(projectNameNode.path)
                            tree.expandPath(projectNamePath) // Expand to see lib folder

                            val libNode = findFolderInNode(projectNameNode, "lib")
                            if (libNode != null) {
                                val libPath = TreePath(libNode.path)
                                tree.expandPath(libPath)

                                val nodeFilesMap = getFileNamesInNode(tree, libNode)

                                nodeFilesMap.forEach { file, node ->
                                    val libraryNode = findFolderInNode(node, file)
                                    libraryNode?.childCount?.let {
                                        if (it == 0) {
                                            addJarToProjectLibrary(
                                                convertVirtualFileToFile(
                                                    getVirtualFileFromMutableTreeNode(libraryNode)
                                                ), project
                                            )
                                        }
                                    }

                                }


                            } else {
                                println("lib folder not found inside project folder")
                            }
                        } else {
                            println("Project name folder not found")
                        }
                    }
                }
            }
        }
    }

    private fun findProjectNameNode(
        tree: javax.swing.JTree,
        rootNode: DefaultMutableTreeNode,
        projectName: String
    ): DefaultMutableTreeNode? {
        for (i in 0 until rootNode.childCount) {
            val child = rootNode.getChildAt(i) as DefaultMutableTreeNode
            val userObject = child.userObject

            // Check if this matches project name
            if (userObject.toString().contains(projectName) ||
                (userObject is com.intellij.ide.projectView.impl.nodes.PsiDirectoryNode &&
                        userObject.virtualFile?.name == projectName)
            ) {
                return child
            }
        }
        return null
    }

    private fun findFolderInNode(parentNode: DefaultMutableTreeNode, folderName: String): DefaultMutableTreeNode? {
        for (i in 0 until parentNode.childCount) {
            val child = parentNode.getChildAt(i) as DefaultMutableTreeNode
            val userObject = child.userObject

            // Check if this is the lib folder
            if (userObject.toString().contains(folderName) ||
                (userObject is com.intellij.ide.projectView.impl.nodes.PsiDirectoryNode &&
                        userObject.virtualFile?.name == folderName)
            ) {
                return child
            }
        }
        return null
    }


    private fun getFileNamesInNode(tree: JTree, parentNode: DefaultMutableTreeNode): Map<String, DefaultMutableTreeNode > {
        val fileNames = mutableMapOf<String, DefaultMutableTreeNode >()

        for (i in 0 until parentNode.childCount) {
            val child = parentNode.getChildAt(i) as DefaultMutableTreeNode
            val userObject = child.userObject

            when (userObject) {
                is com.intellij.ide.projectView.impl.nodes.PsiFileNode -> {
                    userObject.virtualFile?.name?.let { fileNames.put(it, parentNode, ) }
                }

                is com.intellij.ide.projectView.impl.nodes.PsiDirectoryNode -> {

                    if (userObject.virtualFile?.name == null) continue;
                    val subLibNode = findFolderInNode(parentNode, userObject.virtualFile!!.name)
                    if (subLibNode != null) {
                        val libPath = TreePath(subLibNode.path)
                        tree.expandPath(libPath)
                        fileNames.putAll(getFileNamesInNode(tree, subLibNode))
                    }
                }
            }
        }

        return fileNames
    }

    private fun getVirtualFileFromMutableTreeNode(node: DefaultMutableTreeNode): VirtualFile? {
        val nodeObject = node.userObject

        if (nodeObject is PsiFileNode) {
            val psiFile = nodeObject.value          // PsiFile
            return psiFile?.virtualFile
        }

        return null;
    }

    private fun convertVirtualFileToFile(virtualFile: VirtualFile?): File? {
        if (virtualFile == null) return null

        return if (virtualFile.isInLocalFileSystem) {
            File(virtualFile.path)
        } else {
            null // not a local file
        }
    }

    fun addJarToProjectLibrary(jarFile: File?, project: com.intellij.openapi.project.Project) {
        if (jarFile == null || !jarFile.name.endsWith(".jar")) return
        val libraryTable = LibraryTablesRegistrar.getInstance().getLibraryTable(project)
        val libraryModel = libraryTable.modifiableModel

        val modules = ModuleManager.getInstance(project).modules
        val module: Module = modules.first() // or pick by name

        ApplicationManager.getApplication().runWriteAction {
            // Create new library


            val library = libraryModel.createLibrary(jarFile.nameWithoutExtension)
            val libModifiableModel = library.modifiableModel

            val url = VfsUtil.getUrlForLibraryRoot(jarFile)
            libModifiableModel.addRoot(url, OrderRootType.CLASSES)
            libModifiableModel.commit()
            libraryModel.commit()

// Attach the library to a module
            val moduleModel = ModuleRootManager.getInstance(module).modifiableModel
            moduleModel.addLibraryEntry(library)
            moduleModel.commit()
        }
    }

}