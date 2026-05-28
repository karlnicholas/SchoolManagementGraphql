package org.example.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Table;

import java.util.Set;

@Table("school") // Apply to all entities: @Table("school"), @Table("instructor"), @Table("student")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class School {
    @Id
    private Long id;
    private String name;

    @Transient @ToString.Exclude private Set<Course> courses;
    @Transient @ToString.Exclude private Set<Student> students;
    @Transient @ToString.Exclude private Set<Instructor> instructors;
}
