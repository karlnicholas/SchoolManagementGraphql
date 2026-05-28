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
// ... lombok imports

@Table("course") // Apply to all entities: @Table("school"), @Table("instructor"), @Table("student")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Course {
  @Id
  private Long id;
  private String name;
  private Long schoolId;
  private Long instructorId;

  @Transient @ToString.Exclude private School school;
  @Transient @ToString.Exclude private Instructor instructor;
  @Transient @ToString.Exclude private Set<Student> students;
}

