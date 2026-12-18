package me.cezar.shader

import org.lwjgl.opengl.GL20.*
import java.lang.Exception
import java.nio.charset.StandardCharsets

class Shader(var name: String?) {

    var program: Int = 0
    var vertex: Int = 0
    var fragment: Int = 0

    fun load() {
        vertex = glCreateShader(GL_VERTEX_SHADER)
        fragment = glCreateShader(GL_FRAGMENT_SHADER)

        var code: String = loadShaderFile(Type.VERTEX)
        glShaderSource(vertex, code)
        glCompileShader(vertex)
        code = loadShaderFile(Type.FRAGMENT)
        glShaderSource(fragment, code)
        glCompileShader(fragment)

        program = glCreateProgram()
        glAttachShader(program, vertex)
        glAttachShader(program, fragment)
        glLinkProgram(program)

        glDetachShader(program, vertex)
        glDetachShader(program, fragment)
        glDeleteShader(vertex)
        glDeleteShader(fragment)
    }

    fun bind() {
        glUseProgram(program)
    }

    fun delete() {
        glDeleteProgram(program)
    }

    private fun loadShaderFile(type: Type): String {
        val resource: String = SHADER_DIR + name + type.extension
        try {
            this.javaClass.getResourceAsStream(resource).use { stream ->
                if (stream == null) return ""
                return String(stream.readAllBytes(), StandardCharsets.UTF_8)
            }
        } catch (e: Exception) {
        }

        return ""
    }

    private enum class Type
        (val extension: String) {
        VERTEX(".vert"),
        FRAGMENT(".frag")
    }

    fun setUniform1i(name: String, value: Int) {
        glUniform1i(glGetUniformLocation(program, name), value)
    }

    fun setUniform1f(name: String, value: Float) {
        glUniform1f(glGetUniformLocation(program, name), value)
    }

    fun setUniform2f(name: String, x: Float, y: Float) {
        glUniform2f(glGetUniformLocation(program, name), x, y)
    }

    companion object {

        private const val SHADER_DIR = "/shader/"

    }
}
