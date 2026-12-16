package ru.mirea.relogo;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.relogo.gall.domain.Client;
import ru.mirea.relogo.gall.repository.ClientRepository;
import ru.mirea.relogo.belov.domain.MovingOrderModel;
import ru.mirea.relogo.belov.repository.MovingOrderRepository;
import ru.mirea.relogo.belov.service.ComplexityCalculator;
import ru.mirea.relogo.abdykalykov.domain.EmployeeRole;
import ru.mirea.relogo.abdykalykov.domain.Employee;
import ru.mirea.relogo.abdykalykov.repository.EmployeeRepository;

@Component
@RequiredArgsConstructor
public class DemoData implements ApplicationRunner {
  private final ClientRepository clients;
  private final EmployeeRepository employees;
  private final MovingOrderRepository orders;


  @Override
  @Transactional
  public void run(ApplicationArguments args) {

    if (clients.count() > 0 || employees.count() > 0 || orders.count() > 0) return;
    var c = new Client();
    c.setName("Иван Петров");
    c.setPhone("+7 900 111-22-33");
    c.setEmail("ivan@example.org");
    clients.save(c);
    var c2 = new Client();
    c2.setName("ООО Новый офис");
    c2.setPhone("+7 900 222-33-44");
    c2.setEmail("office@example.org");
    clients.save(c2);
    var e = new Employee();
    e.setFullName("Алексей Смирнов");
    e.setPhone("+7 900 333-44-55");
    e.setRole(EmployeeRole.FOREMAN);
    e.setSalary(80000);
    employees.save(e);
    for (int i = 1; i <= 3; i++) {
      var o = new MovingOrderModel();
      o.setOrderNumber("RG-00" + i);
      o.setClient(i == 3 ? c2 : c);
      o.setForeman(e);
      o.setStartAddress("Москва, улица Ленина, " + i);
      o.setEndAddress("Москва, улица Мира, " + (i + 10));
      o.setDescription(i == 3 ? "Переезд офиса" : "Квартирный переезд");
      o.setMass(i * 400);
      o.setFragile(i == 2);
      o.setComplexity(ComplexityCalculator.calculate(o.getMass(), o.isFragile()));
      o.getTags().add(i == 3 ? "офис" : "квартира");
      orders.save(o);
    }
  }
}
