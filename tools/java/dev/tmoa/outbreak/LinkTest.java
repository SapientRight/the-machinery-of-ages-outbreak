package dev.tmoa.outbreak;

import java.util.Set;
import java.util.TreeSet;

/** Loads and links every class the way the event bus does. Prints the ones that cannot live without a missing mod. */
public final class LinkTest {
    public static void main(String[] names) {
        Set<String> broken = new TreeSet<>();
        for (String name : names) {
            try {
                Class<?> type = Class.forName(name, false, LinkTest.class.getClassLoader());
                type.getDeclaredMethods();
                type.getDeclaredFields();
                type.getDeclaredConstructors();
            } catch (LinkageError | ClassNotFoundException e) {
                broken.add(name.substring(name.lastIndexOf('.') + 1));
            }
        }
        System.out.println(String.join(",", broken));
    }
}