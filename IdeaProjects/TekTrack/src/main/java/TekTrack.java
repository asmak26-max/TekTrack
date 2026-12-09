// MAVEN , JDBC & GIT

import java.util.*;
import java.io.*;
import java.sql.*;

abstract class User{
    private String name;
    private String email;

    User(String name, String email){
        this.name=name;
        this.email=email;
    }

    public String getName(){
        return name;
    }

    public String getEmail(){
        return email;
    }

    public abstract String getRole();

}

interface Assignable{
    void assignTasks(Task task);
}

class Intern extends User implements Assignable{
    private String college;

    Intern(String name, String email, String college){
        super(name,email);
        this.college=college;
    }
    @Override
    public String getRole(){
        return "Intern";
    }

    @Override
    public void assignTasks(Task task){
        System.out.println(task.getTitle()+" assigned !");
    }
}

class Mentor extends User{
    private String expertise;

    Mentor(String name, String email, String expertise){
        super(name,email);
        this.expertise = expertise;
    }
    @Override
    public String getRole(){
        return "Mentor";
    }
}

class Task {
    private String title = "";
    private int prio = 0;
    private char doneS = 'n';

    Task(String title, int prio, char doneS) {
        this.title = title;
        this.prio = prio;
        this.doneS = doneS;
    }

    public String getTitle(){
        return title;
    }
    public int getPrio(){return prio; }
    public char getDoneS(){ return doneS; }

    public void displayT(){
        System.out.println("Title: "+title+ " | Priority: "+prio+" | Done Status: "+doneS);
    }
}

// Raising your own exceptions
class InvalidTaskException extends Exception {
    public InvalidTaskException(String msg){
        super(msg);
    }
}

class Db{


    private static final String URL = "jdbc:mysql://localhost:3306/tektrack";
    private static final String USER = "root";
    private static final String PASSWORD = System.getenv("DB_PASSWORD");

    public static Connection getConnection() throws SQLException{
        System.out.println("Password exists: " + (PASSWORD != null && !PASSWORD.isBlank()));


        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}

class TaskDAO {

    public void addTasks(Task newT) throws SQLException{
        String sql = "INSERT INTO tasks(title , priority, done_status) VALUES (?,?,?)";

        try(Connection con = Db.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, newT.getTitle());
            ps.setInt(2, newT.getPrio());
            ps.setString(3, String.valueOf(newT.getDoneS()));
            ps.executeUpdate();
        }

    }

    public List<Task> findAll() throws SQLException{
        String sql = "SELECT * FROM tasks ORDER BY priority ";
        List<Task> tasks =new ArrayList<>();
        try(Connection con = Db.getConnection();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()){
            while(rs.next()){
                Task t = new Task(rs.getString("title"), rs.getInt("priority"), rs.getString("done_status").charAt(0));
                tasks.add(t);
            }
        }
        return tasks;
    }

    public boolean updateTitle(int task_Id)throws SQLException{
        String sql = "UPDATE tasks SET title = 'Install Libraries' where task_Id= ? ";
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)){
            ps.setInt(1,task_Id);
            return ps.executeUpdate()>0;
        }
    }

    public boolean deleteById(int task_Id) throws SQLException{
        String sql = "DELETE from tasks where task_Id = ?";
        try(Connection con = Db.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setInt(1, task_Id);
            return ps.executeUpdate() > 0;
        }
    }
}


public class TekTrack {
    private ArrayList<Task> tasks = new ArrayList<>();
    private HashMap<String, User> userMap =new HashMap<>();

    public void addTasks(Task newT) throws InvalidTaskException{
        if(newT.getTitle().isBlank()){
            throw new InvalidTaskException("Task Title can't be blank..");
        }
        tasks.add(newT);
        System.out.println("Task added !");

        try(PrintWriter out = new PrintWriter(new FileWriter("Tasks.txt"))){
            for(Task t : tasks){
                out.println("Title: "+t.getTitle()+ " | Priority: "+ t.getPrio()+" | Done Status: "+t.getDoneS());
            }
        } catch (IOException e){
            System.out.println("couldn't save tasks "+ e.getMessage());
        }
    }

    public void listTasks() {
        if (tasks.isEmpty()) {
            System.out.println("List is empty.. ");
            return;
        }

        for (int i = 0; i < tasks.size(); i++) {

            System.out.print(i + 1 + ".");
            tasks.get(i).displayT();
        }

        try(BufferedReader in = new BufferedReader(new FileReader("Tasks.txt"))){
            String line;
            while((line=in.readLine())!=null){
                System.out.println(line);
            }
        }catch(IOException e){
            System.out.println("can't read , No saved tasks "+e.getMessage());
        }
    }

    public void addUsers(Scanner sc){
        int type;
        System.out.println("1. Add Intern \n2. Add Mentor");
        type=sc.nextInt();
        sc.nextLine();

        if(type != 1 && type != 2) {
            System.out.println("Invalid choice!");
            return;
        }

        System.out.println("Enter Name: ");
        String name = sc.nextLine();

        System.out.println("Enter Email: ");
        String email = sc.nextLine();

        if(userMap.containsKey(email)){
            System.out.println("Email already exists !");
            return;
        }

        switch (type){
            case 1:
                System.out.println("Enter College: ");
                String college = sc.nextLine();
                userMap.put(email,new Intern(name ,email,college));
                System.out.println("Intern added !");
                break;

            case 2:
                System.out.println("Enter Expertise: ");
                String expertise = sc.nextLine();
                userMap.put(email,new Mentor(name ,email,expertise));
                System.out.println("Mentor added !");
                break;

            default :
                System.out.println("inavlid choice");
        }

    }

    public void viewUsers(){
        if (userMap.isEmpty()) {
            System.out.println("User List is empty.. ");
            return;
        }
        for(User u : userMap.values()){
            System.out.println(u.getName()+" | "+ u.getEmail()+ " | "+ u.getRole());
        }
    }

    public void searchTask(String title){

        for (Task t : tasks) {

            if(t.getTitle().equalsIgnoreCase(title)){
                t.displayT();
                return;
            }

        }

        System.out.println("Title not found ..");
    }

    public void deleteTask(String title){

        boolean removed = tasks.removeIf(t -> t.getTitle().equalsIgnoreCase(title) );

        if(removed){
            System.out.println("Task deleted ..");
        }else{
            System.out.println("Task not found ..");
        }

    }

    public void viewDone(){
        long cnt = tasks.stream()
                .filter(t -> t.getDoneS()=='y'|| t.getDoneS()=='Y')
                .count();

        System.out.println("Completed tasks: " + cnt);
    }

    public static void main(String[] a) {



        Scanner sc = new Scanner(System.in);
        TekTrack tr = new TekTrack();
        int ch=0;

        TaskDAO dao = new TaskDAO();
        try{
//            dao.addTasks(new Task("Install Jdk",1,'Y'));

            for(Task t : dao.findAll()){
                System.out.println("Title: "+ t.getTitle()+ " | Priority: "+t.getPrio()+" | Done Status: "+t.getDoneS());
            }
        }catch(SQLException e){
            System.out.println("Database error : "+ e.getMessage());
        }

        do {
            System.out.println("\nSelect an option : ");
            System.out.println("1. Add Tasks(INSERT) \n2. View Tasks(SELECT) \n3. Add User \n4. View Users \n5. Search Task \n6. Update Task(CRUD) \n7. Delete Task(CRUD) \n8. View Done Tasks \n9. Exit");

            try{
                ch = sc.nextInt();
                sc.nextLine();
            }
            catch(InputMismatchException e){
                System.out.println("Enter numbers only.. ");
                sc.nextLine();
                ch=0;
            }

            switch (ch) {
                case 1:
                    System.out.println("Enter Task title: ");
                    String title = sc.nextLine();

                    System.out.println("Enter Task priority : ");
                    int prio = sc.nextInt();

                    System.out.println("Enter Task Done Status (Y/N) : ");
                    char doneS = sc.next().charAt(0);
                    sc.nextLine();

                    Task t = new Task(title, prio, doneS);
                    try{
                        if(title.isBlank()){
                            throw new InvalidTaskException("Title can't be blank ..");
                        }
                        dao.addTasks(t);
                        System.out.println("Task saved to Databse..");
                    }
                    catch(InvalidTaskException | SQLException e){
                        System.out.println(e.getMessage());
                    }
                    break;

                case 2:
                    try {
                        List<Task> allTasks = dao.findAll();

                        if (allTasks.isEmpty()) {
                            System.out.println("No tasks found!");
                        }

                        for (Task t1 : allTasks) {
                            t1.displayT();
                        }

                    } catch (SQLException e) {
                        System.out.println(e.getMessage());
                    }
                    break;

                case 3 :
                    tr.addUsers(sc);
                    break;

                case 4 :
                    tr.viewUsers();
                    break;

                case 5 :
                    System.out.println("Enter task title to search : ");
                    String s = sc.nextLine();
                    tr.searchTask(s);
                    break;

                case 6 :
                    System.out.println("Enter Task ID to update:");
                    int updateId = sc.nextInt();
                    sc.nextLine();

                    try {
                        boolean updated = dao.updateTitle(updateId);

                        System.out.println(updated
                                ? "Task updated!"
                                : "Task not found!");

                    } catch (SQLException e) {
                        System.out.println(e.getMessage());
                    }
                    break;

                case 7:
                    System.out.println("Enter Task ID to delete:");
                    int deleteId = sc.nextInt();
                    sc.nextLine();

                    try {
                        boolean deleted = dao.deleteById(deleteId);

                        System.out.println(deleted
                                ? "Task deleted!"
                                : "Task not found!");

                    } catch (SQLException e) {
                        System.out.println(e.getMessage());
                    }
                    break;


                case 8 :
                    tr.viewDone();
                    break;

                case 9 :
                    System.out.println("Bye");
                    break;

                default:
                    System.out.println("Invalid input");
            }

        } while (ch != 9);

        sc.close();
    }
}



