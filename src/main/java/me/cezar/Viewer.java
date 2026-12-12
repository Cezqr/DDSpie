package me.cezar;

import me.cezar.dds.DirectDrawSurface;
import org.lwjgl.opengl.GL;

import java.awt.*;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_TEXTURE_BASE_LEVEL;
import static org.lwjgl.opengl.GL12.GL_TEXTURE_MAX_LEVEL;
import static org.lwjgl.opengl.GL13.glCompressedTexImage2D;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class Viewer
{

    long window;
    int texture;
    int program;
    int vao;

    final DirectDrawSurface dds;
    final Color clear = new Color(255, 255, 255);

    public Viewer(DirectDrawSurface dds)
    {
        this.dds = dds;
    }

    public void run()
    {
        this.init();

        while (!glfwWindowShouldClose(window))
        {
            this.render();
            glfwPollEvents();
        }

        this.finish();
    }

    public void init()
    {
        glfwInit();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 4);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 1);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        window = glfwCreateWindow(dds.getWidth(), dds.getHeight(), "DDSpie", NULL, NULL);
        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        glfwShowWindow(window);

        GL.createCapabilities();

        glClearColor(clear.getRed(), clear.getGreen(), clear.getBlue(), clear.getAlpha());

        texture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_BASE_LEVEL, 0);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, 0);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glCompressedTexImage2D(GL_TEXTURE_2D, 0, dds.glFormat, dds.getWidth(), dds.getHeight(), 0, dds.mainSurface);

        vao = glGenVertexArrays();
        glBindVertexArray(vao);

        String vertexShader = """
        #version 410 core
        
        out vec2 texCoord;
        
        void main() {
            // Generates UVs: (0,0), (2,0), (0,2)
            texCoord = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
        
            // Maps UVs to Clip-Space: (-1,1), (3,1), (-1,-3)
            gl_Position = vec4(texCoord.x * 2.0 - 1.0, 1.0 - texCoord.y * 2.0, 0.0, 1.0);
        }
        """;
        int vertex = glCreateShader(GL_VERTEX_SHADER);
        glShaderSource(vertex, vertexShader);
        glCompileShader(vertex);

        String fragmentShader = """
        #version 410 core
        in vec2 texCoord;
        
        out vec4 color;

        uniform sampler2D inTexture;

        void main() {
            color = texture(inTexture, texCoord);
        }
        """;
        int fragment = glCreateShader(GL_FRAGMENT_SHADER);
        glShaderSource(fragment, fragmentShader);
        glCompileShader(fragment);

        program = glCreateProgram();
        glAttachShader(program, vertex);
        glAttachShader(program, fragment);
        glLinkProgram(program);
        glUniform1i(glGetUniformLocation(program, "inTexture"), 0);
        glUseProgram(program);

        glDetachShader(program, vertex);
        glDetachShader(program, fragment);
        glDeleteShader(vertex);
        glDeleteShader(fragment);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    }

    public void render()
    {
        glClear(GL_COLOR_BUFFER_BIT);

        glDrawArrays(GL_TRIANGLES, 0, 3);

        glfwSwapBuffers(window);
    }

    public void finish()
    {
        glDeleteTextures(texture);
        glDeleteProgram(program);
        glDeleteVertexArrays(vao);
        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);
        glfwTerminate();
    }



}
