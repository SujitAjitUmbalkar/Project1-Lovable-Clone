package com.codingshuttle.projects.lovable_clone.dto.project;


public record FileNode(
        String path
)
{
    @Override
    public String toString() {
//        return "FileNode{" +
//                "path='" + path + '\'' +
//                '}';

        return path;
    }
}

// advisor used to share file tree in detailed format , dont need that because of token usage , so pass only path