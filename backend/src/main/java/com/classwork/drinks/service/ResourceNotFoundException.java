package com.classwork.drinks.service;

public class ResourceNotFoundException extends RuntimeException {

    private final String resource;

    public ResourceNotFoundException(String resource, Object identifier) {
        super(resource + " " + identifier + " was not found");
        this.resource = resource;
    }

    public String getResource() {
        return resource;
    }
}
