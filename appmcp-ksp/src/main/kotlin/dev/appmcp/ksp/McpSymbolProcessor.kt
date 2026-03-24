package dev.appmcp.ksp

import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.*
import com.squareup.kotlinpoet.*
import com.squareup.kotlinpoet.ksp.writeTo

/**
 * Generates a McpGeneratedRegistry class containing all @McpTool and @McpResource
 * registrations, eliminating runtime reflection.
 */
class McpSymbolProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val toolAnnotation = "dev.appmcp.annotations.McpTool"
        val resourceAnnotation = "dev.appmcp.annotations.McpResource"

        val toolFunctions = resolver.getSymbolsWithAnnotation(toolAnnotation)
            .filterIsInstance<KSFunctionDeclaration>()

        val resourceFunctions = resolver.getSymbolsWithAnnotation(resourceAnnotation)
            .filterIsInstance<KSFunctionDeclaration>()

        if (!toolFunctions.iterator().hasNext() && !resourceFunctions.iterator().hasNext()) {
            return emptyList()
        }

        // Group by containing class
        val byClass = (toolFunctions + resourceFunctions)
            .groupBy { it.parentDeclaration as? KSClassDeclaration }

        byClass.forEach { (classDecl, _) ->
            if (classDecl == null) {
                logger.warn("@McpTool/@McpResource on top-level functions not supported yet")
                return@forEach
            }
            generateRegistryFor(
                classDecl,
                toolFunctions.filter { it.parentDeclaration == classDecl }.toList(),
                resourceFunctions.filter { it.parentDeclaration == classDecl }.toList(),
                codeGenerator
            )
        }

        return emptyList()
    }

    private fun generateRegistryFor(
        classDecl: KSClassDeclaration,
        tools: List<KSFunctionDeclaration>,
        resources: List<KSFunctionDeclaration>,
        codeGenerator: CodeGenerator
    ) {
        val packageName = classDecl.packageName.asString()
        val className = classDecl.simpleName.asString()
        val generatedClassName = "${className}McpRegistry"

        val fileSpec = FileSpec.builder(packageName, generatedClassName)
            .addType(
                TypeSpec.classBuilder(generatedClassName)
                    .primaryConstructor(
                        FunSpec.constructorBuilder()
                            .addParameter("impl", ClassName(packageName, className))
                            .build()
                    )
                    .addProperty(
                        PropertySpec.builder("impl", ClassName(packageName, className))
                            .initializer("impl")
                            .addModifiers(KModifier.PRIVATE)
                            .build()
                    )
                    .addFunction(buildRegisterAllFun(tools, resources))
                    .build()
            )
            .build()

        fileSpec.writeTo(codeGenerator, aggregating = false)
    }

    private fun buildRegisterAllFun(
        tools: List<KSFunctionDeclaration>,
        resources: List<KSFunctionDeclaration>
    ): FunSpec {
        val builder = FunSpec.builder("registerAll")
            .addParameter("service", ClassName("dev.appmcp.service", "McpForegroundService"))

        tools.forEach { fn ->
            val ann = fn.annotations.first { it.shortName.asString() == "McpTool" }
            val name = ann.arguments.first { it.name?.asString() == "name" }.value as String
            val desc = ann.arguments.first { it.name?.asString() == "description" }.value as String
            builder.addStatement(
                "service.registerTool(%S, %S) { args, session -> impl.${fn.simpleName.asString()}(args, session) }",
                name, desc
            )
        }

        resources.forEach { fn ->
            val ann = fn.annotations.first { it.shortName.asString() == "McpResource" }
            val uri = ann.arguments.first { it.name?.asString() == "uri" }.value as String
            val name = ann.arguments.first { it.name?.asString() == "name" }.value as String
            builder.addStatement(
                "service.registerResource(%S, %S) { u, session -> impl.${fn.simpleName.asString()}(u, session) }",
                uri, name
            )
        }

        return builder.build()
    }
}
