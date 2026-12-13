# AI Studio Challenge CufflessAI: An Educational Blood Pressure Estimation

> 💡 **Note for the team:** This is just a template. Update the above title with your AI Studio Challenge Project name. Remove all guidance notes and example text in this template and populate this README with your own content. You can work on this README throughout AI Studio, and get feedback from your AI Studio Coach and Challenge Advisor before finalizing it.  

---

### 👥 **Team Members**

| Name                | GitHub Handle | Contribution                                                             |
|---------------------|---------------|--------------------------------------------------------------------------|
| Alexi Casco         | @alexileic    | __                                                                       |
| Anitra Ogashi       | @ao-hello     | __                                                                       |
| Gabe Shah           | @gabeashah    | __                                                                       |
| Jade Pham           | @jadepham71   | __                                                                       |
| Jayden Allen        | @TechJay7     | __                                                                       |
| Moyin Ogunjobi      | @_            | __                                                                       |
| Pooja Parthasarathy | @poojabio     | __                                                                       |
| Tishan Ranashinghe  | @tishanr      | __                                                                       |

---

## 🎯 **Project Highlights**

**Example:**

- Developed a machine learning model using `[model type/technique]` to address `[challenge project task]`.
- Achieved `[key metric or result]`, demonstrating `[value or impact]` for `[host company]`.
- Generated actionable insights to inform business decisions at `[host company or stakeholders]`.
- Implemented `[specific methodology]` to address industry constraints or expectations.

---

## 👩🏽‍💻 **Setup and Installation**

**Provide step-by-step instructions so someone else can run your code and reproduce your results. Depending on your setup, include:**

* How to clone the repository
* How to install dependencies
* How to set up the environment
* How to access the dataset(s)
* How to run the notebook or scripts

---

## 🏗️ **Project Overview**

**Describe:**

- How this project is connected to the Break Through Tech AI Program
- Your AI Studio host company and the project objective and scope
- The real-world significance of the problem and the potential impact of your work

---

## 📊 **Data Exploration**

**You might consider describing the following (as applicable):**

* The dataset(s) used: origin, format, size, type of data
* Data exploration and preprocessing approaches
* Insights from your Exploratory Data Analysis (EDA)
* Challenges and assumptions when working with the dataset(s)

**Potential visualizations to include:**

* Plots, charts, heatmaps, feature visualizations, sample dataset images

---

## 🧠 **Model Development**

**You might consider describing the following (as applicable):**

* Model(s) used (e.g., CNN with transfer learning, regression models)
* Feature selection and Hyperparameter tuning strategies
* Training setup (e.g., % of data for training/validation, evaluation metric, baseline performance)


---

## 📈 **Results & Key Findings**

### Phase 1 Results

| Model | Systolic RMSE | Diastolic RMSE |
|---|---:|---:|
| Linear Regression | 21.49 | 11.25 |
| KNN | 21.96 | 12.20 |
| SVR | 17.98 | 9.03 |
| MLP | 22.46 | 10.56 |
| AdaBoost | 20.75 | 11.17 |
| Random Forest | 22.03 | 12.30 |
| XGBoost | 20.82 | 10.89 |

### Phase 2 Results

| Model | Systolic MAE | Diastolic MAE |
|---|---:|---:|
| LightGBM | 17.05 | 8.67 |
| TCN | 16.63 | 8.14 |
| **1D ResNet** | **11.95** | **6.19** |

All error values are reported in mmHg. These results reflect the experiments reported in our project presentation. Differences in dataset splitting and model configurations should be considered when comparing performance across experiments.

### Key Findings

- ResNet achieved the lowest reported MAE for both systolic and diastolic blood pressure among our Phase 2 models.
- Learning directly from PPG waveforms demonstrated potential for improving blood pressure estimation.
- Systolic blood pressure was more difficult to predict than diastolic blood pressure.
- Models tended to overestimate lower blood pressure values and underestimate higher blood pressure values.
- The weighted loss experiment did not improve overall ResNet validation performance.
- Additional feature engineering demonstrated potential for further model improvement.

### Clinical Applicability

Although ResNet demonstrated promising results, the model did not meet the referenced AAMI blood pressure error benchmark.

Further improvements in prediction accuracy, patient-level validation, and clinical testing are necessary before this approach can be considered for clinical or commercial deployment.

**Disclaimer:** This project is intended for educational and research purposes and should not be used for medical diagnosis or treatment.



---

## 🚀 **Next Steps**

**You might consider addressing the following (as applicable):**

* What are some of the limitations of your model?
* What would you do differently with more time/resources?
* What additional datasets or techniques would you explore?

---

## 📝 **License**

Specify how your project can be used by others. Choose an appropriate license and link it here (e.g., MIT, Apache 2.0). Make sure your Challenge Advisor approves of the selected license type. 

**Example:**
This project is licensed under the MIT License.

---

## 📄 **References** 

- [“Two heads are better than one” — Ensemble Methods in Machine Learning](https://medium.com/@mlingyi99/two-heads-are-better-than-one-ensemble-methods-in-machine-learning-42497dda752f)
- [VTaC: A Benchmark Dataset of Ventricular Tachycardia Alarms from ICU Monitors](https://proceedings.neurips.cc/paper_files/paper/2023/file/7a53bf4e02022aad32a4019d41b3b476-Paper-Datasets_and_Benchmarks.pdf)
- [PulseImpute: A Novel Benchmark Task for Pulsative Physiological Signal Imputation](https://proceedings.neurips.cc/paper_files/paper/2022/file/ac01e21bb14609416760f790dd8966ae-Paper-Datasets_and_Benchmarks.pdf)
- [WildPPG: A Real-World PPG Dataset of Long Continuous Recordings](https://proceedings.neurips.cc/paper_files/paper/2024/file/0433292a3eb101df8f4d72a63f5410d4-Paper-Datasets_and_Benchmarks_Track.pdf)
- [Neuro Psychology](https://neuropsychology.github.io/NeuroKit/functions/ppg.html)
- [Exploring supervised machine learning models to estimate blood pressure using non-fiducial features of the photoplethysmogram (PPG) and its derivatives](https://pmc.ncbi.nlm.nih.gov/articles/PMC12511243/)
- [A benchmark for machine-learning based non-invasive blood pressure estimation using photoplethysmogram](https://www.nature.com/articles/s41597-023-02020-6)
  

---

## 🙏 **Acknowledgements**

We would like to thank Break Through Tech AI and Microsoft for providing us with the opportunity to work on this project.

A special thank you to:

- Anshul Rehpade our AI Studio Coach
- Wee Hyong Tok our Challenge Advisor
- Fatima Rafique our Challenge Advisor

We deeply value their guidance, technical feedback, mentorship, and support throughout this project. Furthermore, we wish to acknowledge all team members for their collaboration, dedication, and commitment to the project's success.
