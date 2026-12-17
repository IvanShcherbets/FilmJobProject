package project;

import java.awt.EventQueue;
import java.awt.Font;
import java.util.Collection;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JButton;
import javax.swing.JRadioButton;
import javax.swing.ButtonGroup;
import javax.swing.BoxLayout;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import org.kie.api.KieServices;
import org.kie.api.definition.type.FactType;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.ClassObjectFilter;

public class Main extends JFrame {
    private static final long serialVersionUID = 1L;
    private JPanel contentPane;
    private JLabel questionLabel;
    private JPanel optionsPanel;
    private JButton nextButton;
    private ButtonGroup answerGroup;
    private KieSession kieSession;
    private FactType questionType;
    private FactType answerType;
    private FactType resultType;
    private Object currentQuestion;

    public static void main(String[] args) {
        EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    Main frame = new Main();
                    frame.startConsultation();
                    frame.setVisible(true);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public Main() {
        setTitle("Job in Film Industry");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setBounds(100, 100, 1600, 900);
        setResizable(false);
        setLocationRelativeTo(null);

        contentPane = new JPanel();
        contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
        setContentPane(contentPane);
        contentPane.setLayout(null);

        questionLabel = new JLabel("");
        questionLabel.setFont(new Font("Dialog", Font.BOLD, 40));
        questionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        questionLabel.setBounds(40, 30, 1520, 160);
        contentPane.add(questionLabel);

        nextButton = new JButton("Next");
        nextButton.setFont(new Font("Dialog", Font.PLAIN, 36));
        nextButton.setBounds(650, 700, 300, 90);
        nextButton.setEnabled(false);
        contentPane.add(nextButton);

        optionsPanel = new JPanel();
        optionsPanel.setBounds(200, 230, 1200, 400);
        optionsPanel.setLayout(new BoxLayout(optionsPanel, BoxLayout.Y_AXIS));
        contentPane.add(optionsPanel);

        nextButton.addActionListener(e -> {
            if (currentQuestion == null) {
                kieSession.dispose();
                System.exit(0);
            } else {
                submitAnswer();
            }
        });
    }

    private void startConsultation() {
        KieServices services = KieServices.Factory.get();
        KieContainer container = services.getKieClasspathContainer();
        kieSession = container.newKieSession("ksession-rules");
        questionType = kieSession.getKieBase().getFactType("com.sample.rules", "Question");
        answerType = kieSession.getKieBase().getFactType("com.sample.rules", "Answer");
        resultType = kieSession.getKieBase().getFactType("com.sample.rules", "Result");
        kieSession.fireAllRules();
        refreshInterface();
    }

    private void refreshInterface() {
        optionsPanel.removeAll();
        nextButton.setEnabled(false);
        nextButton.setText("Next");
        currentQuestion = null;
        Collection<?> results = kieSession.getObjects(new ClassObjectFilter(resultType.getFactClass()));

        if (!results.isEmpty()) {
            Object result = results.iterator().next();
            questionLabel.setText((String) resultType.get(result, "value"));
            nextButton.setText("Exit");
            nextButton.setEnabled(true);
        } else {
            Collection<?> questions = kieSession.getObjects(new ClassObjectFilter(questionType.getFactClass()));

            if (!questions.isEmpty()) {
                currentQuestion = questions.iterator().next();
                questionLabel.setText((String) questionType.get(currentQuestion, "text"));
                List<?> options = (List<?>) questionType.get(currentQuestion, "options");
                answerGroup = new ButtonGroup();

                for (Object option : options) {
                    JRadioButton radioButton = new JRadioButton((String) option);
                    radioButton.setFont(new Font("Dialog", Font.PLAIN, 46));
                    radioButton.setActionCommand((String) option);
                    radioButton.addActionListener(e -> nextButton.setEnabled(true));
                    answerGroup.add(radioButton);
                    optionsPanel.add(radioButton);
                }
            }
        }

        optionsPanel.revalidate();
        optionsPanel.repaint();
    }

    private void submitAnswer() {
        if (currentQuestion == null || answerGroup == null || answerGroup.getSelection() == null) {
            return;
        }

        try {
            Object answer = answerType.newInstance();
            answerType.set(answer, "questionId", questionType.get(currentQuestion, "id"));
            answerType.set(answer, "value", answerGroup.getSelection().getActionCommand());
            kieSession.insert(answer);
            kieSession.delete(kieSession.getFactHandle(currentQuestion));
            kieSession.fireAllRules();
            refreshInterface();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}