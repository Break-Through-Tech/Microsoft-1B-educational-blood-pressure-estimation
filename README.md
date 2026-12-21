# AI Studio Challenge CufflessAI: An Educational Blood Pressure Estimation

### 👥 **Team Members**

| Name                | GitHub Handle | Contribution                                                             |
|---------------------|---------------|--------------------------------------------------------------------------|
| Alexi Casco         | @alexileic    | __                                                                       |
| Anitra Ogashi       | @ao-hello     | Early data exploration and visualization (windowing, ABP-based SBP/DBP labels, cleaning, EDA), a fix to the shared preprocessing so cleaned data was saved, KNN feature engineering and selection, KNN development and tuning, TCN development, training, and evaluation, and comparison of KNN and TCN results against a published UCI benchmark.                                                                       |
| Gabe Shah           | @gabeashah    | Foundational data preprocessing and collaborative refinement, XGBoost development and tuning, 1D ResNet development and CUDA-accelerated training, PPG feature engineering, model optimization, prediction bias analysis, and performance evaluation.                                                                   |
| Jade Pham           | @jadepham71   | __                                                                       |
| Jayden Allen        | @TechJay7     | Random Forest development and hyperparameter tuning, PPG feature engineering, calibrated blood pressure estimation, PPG + ECG ResNet experimentation, and data preprocessing and model comparison documentation.                                                                       |
| Moyinoluwa Ogunjobi | @moyin-oa     | AdaBoost development, hyperparameter tuning, and evaluation; record-level validation split with leakage checks; evaluation with MAE, RMSE, R², and MASE; comparison against a published UCI benchmark; and feature importance analysis. |
| Pooja Parthasarathy | @poojabio     | Built initial supervised approaches using the MLP including multiple architecture setups, hyperparameter fine-tuning and regularization implementations on train/validation/test datasets. Collaborated on constructing LightGBM based models to test prediction metrics and synthesize final model. Contributed to initial EDA including literature review.                                                           |
| Tishan Ranashinghe  | @tishanr      | Built the baseline linear regression model for cuffless blood pressure estimation from PPG signals, extracting 18 statistical features from the PPG waveform and its first and second derivatives; developed an Android app (Kotlin, Jetpack Compose) that runs ONNX models for systolic and diastolic prediction, including DEMO mode that replays held-out UCI test windows with ground truth comparison and LIVE mode that captures PPG from phone camera and flashlight in real time.                                |

---

## 🎯 **Project Highlights**

- Developed an educational machine learning prototype to estimate systolic and diastolic blood pressure using photoplethysmography (PPG) signals.
- Processed 528,807 usable five-second signal windows and implemented recording-level dataset splitting to reduce the risk of data leakage.
- Explored traditional machine learning and deep learning approaches, including Random Forest, SVR, XGBoost, LightGBM, TCN, and ResNet.
- Selected a PPG-only 1D ResNet as our final model, achieving a systolic MAE of 11.947 mmHg and a diastolic MAE of 6.194 mmHg on the held-out test set.
- Investigated feature engineering, blood pressure calibration, ECG integration, and weighted loss to better understand their effects on model performance.

---

## 👩🏽‍💻 **Setup and Installation**

### Prerequisites

- Python 3.10 or newer (Python 3.12 recommended)
- Git
- Jupyter Notebook or Visual Studio Code with Jupyter support
- The UCI Cuff-Less Blood Pressure Estimation dataset

A GPU is recommended but not required for training the deep learning models. All required Python dependencies can be installed using:

```bash
pip install -r requirements.txt
```

### Step 1: Clone the Repository

```bash
git clone https://github.com/Break-Through-Tech/Microsoft-1B-educational-blood-pressure-estimation.git
cd Microsoft-1B-educational-blood-pressure-estimation
```

### Step 2: Create a Virtual Environment

```bash
python -m venv .venv
```

Activate the environment on Windows:

```bash
.venv\Scripts\activate
```

Activate the environment on macOS or Linux:

```bash
source .venv/bin/activate
```

### Step 3: Install Dependencies

```bash
pip install -r requirements.txt
```

### Step 4: Download the Dataset

Download the Cuff-Less Blood Pressure Estimation dataset from the [UCI Machine Learning Repository](https://archive.ics.uci.edu/dataset/340/cuff).

Extract the dataset and place the MATLAB data files in the data directory. Update the dataset paths in the notebooks if necessary.

### Step 5: Run the Notebooks

Open the notebooks directory using Jupyter Notebook or Visual Studio Code.

Select the notebook corresponding to the model you wish to reproduce and run its cells in order. The notebooks cover data preprocessing, feature extraction where applicable, model training, and performance evaluation.

Training time may vary depending on the model and available hardware.

---

## 🏗️ **Project Overview**

CufflessAI was developed in collaboration with Microsoft as part of the Fall 2026 Break Through Tech AI Studio program.

The objective of this project was to explore whether machine learning could estimate systolic and diastolic blood pressure using photoplethysmography (PPG) signals without relying on a traditional blood pressure cuff during prediction.

PPG is an optical measurement that detects changes in blood volume within tissue. This technology is commonly found in devices such as pulse oximeters and wearable fitness trackers. By analyzing the characteristics of these signals, machine learning models may be able to identify patterns associated with blood pressure.

Throughout the project, our team explored traditional regression models, feature engineering techniques, and deep learning architectures to determine which approaches were most effective for blood pressure estimation.

Our final solution was a one-dimensional Residual Neural Network (1D ResNet) that learns directly from PPG waveforms to estimate both systolic and diastolic blood pressure.

The project was designed as an educational machine learning prototype to explore the potential and limitations of cuffless blood pressure estimation, rather than to develop a clinically approved medical device.

---

## 📊 **Data Exploration**

### Dataset

Our team used the [Cuff-Less Blood Pressure Estimation dataset](https://archive.ics.uci.edu/dataset/340/cuff) from the UCI Machine Learning Repository.

The dataset contains physiological signal recordings stored in MATLAB files and includes three signal channels:

| Signal | Description | Sampling Rate |
|---|---|---:|
| PPG | Photoplethysmography | 125 Hz |
| ABP | Arterial Blood Pressure | 125 Hz |
| ECG | Electrocardiography | 125 Hz |

PPG was used as the primary input for blood pressure prediction, while ABP was used to generate reference systolic and diastolic blood pressure labels. ECG was also explored in a separate model experiment.

### Data Preprocessing

For the final model, the recordings were divided into five-second windows, with each window containing 625 samples.

The preprocessing pipeline included:

- Loading physiological signal recordings from the four dataset parts.
- Segmenting recordings into five-second windows.
- Extracting systolic and diastolic blood pressure labels from ABP peaks and valleys.
- Filtering invalid, flat, or noisy signals.
- Applying z-score normalization to individual PPG windows.

After preprocessing, the final pipeline contained 528,807 usable windows.

### Feature Engineering

Several traditional machine learning experiments relied on manually extracted PPG features rather than complete waveforms.

#### Random Forest

For the Random Forest experiments, 12 features were extracted, including measurements related to:

- Heart rate
- Pulse width
- Rise time
- Pulse area
- Waveform steepness
- Statistical signal characteristics

Different feature combinations and window lengths of five and ten seconds were explored. Extracted features were cached to reduce repeated preprocessing and improve experimentation efficiency.

#### KNN

The KNN model predicts a window's blood pressure from the training windows whose features are most similar, so the features decide what the model can "see." KNN weighs every feature equally when it measures similarity, so the goal was a small set of features that each carry some blood pressure information. Because every PPG window was z-scored, each window's mean is 0 and its standard deviation is 1, so amplitude carries no information. Only the timing and shape of the pulse are left to measure.

Eleven features were extracted from each window:

- **Beat timing** (from the detected peak and foot of each pulse): heart rate, heart rate variability, rise time, fall time, and pulse width at half height. Heart rate, rise time, fall time, and pulse width use the median across beats, so one badly detected beat cannot distort them.
- **Whole-window shape:** skewness, kurtosis, and the steepest upslope.
- **Derivative shape:** the skewness of the first derivative (VPG), and the skewness and interquartile range of the second derivative (APG). These come from the non-fiducial features paper listed in our references.

Features were selected using the training data only, to avoid data leakage. A feature was kept if its Spearman correlation with systolic or diastolic blood pressure was at least 0.1, and no pair of features was similar enough to count as a near-duplicate (correlation above 0.9). Heart rate variability was dropped (0.07), leaving 10 features. Every link was weak: the strongest were VPG skewness with systolic BP (0.25), fall time with systolic BP (0.23), and APG interquartile range with diastolic BP (0.21).

#### AdaBoost

AdaBoost used the 18 statistical features from the baseline linear regression: the mean, standard deviation, skewness, kurtosis, and interquartile range of the PPG window and of its first (VPG) and second (APG) derivatives. Because every PPG window is z-scored, the PPG mean and standard deviation are the same for every window, so the model could not learn anything from them.

Unlike the traditional machine learning approaches, the final ResNet learned features directly from normalized PPG waveforms without requiring a separate handcrafted feature vector.

### Training, Validation, and Test Split

The final model used GroupShuffleSplit to divide the dataset by recording groups, targeting a 60/20/20 split.

| Dataset Split | Number of Windows |
|---|---:|
| Training | 319,853 |
| Validation | 104,396 |
| Testing | 104,558 |
| **Total** | **528,807** |

Recording groups were kept separate to reduce the risk of data leakage between the training, validation, and test sets.

Because reliable patient identifiers were unavailable, complete patient-level separation could not be guaranteed.

### Data Challenges and Observations

One challenge was ensuring that noisy or invalid physiological signals did not negatively affect model training. Another was the difficulty of predicting unusually high or low blood pressure values.

Our experiments also used different preprocessing techniques, input features, window lengths, and dataset splits. These differences were considered when interpreting and comparing model performance.

---

## 🧠 **Model Development**

### Baseline Model

A mean prediction baseline was used to establish a reference for model performance. This baseline predicted the mean systolic and diastolic blood pressure values from the training dataset.

The baseline helped determine whether more complex models were learning meaningful relationships between physiological signals and blood pressure.

### Phase 1: Traditional Machine Learning

During the initial phase of the project, our team explored several machine learning models:

- Linear Regression
- K-Nearest Neighbors (KNN)
- Support Vector Regression (SVR)
- Multilayer Perceptron (MLP)
- AdaBoost
- Random Forest
- XGBoost

These experiments helped establish initial performance expectations and identify the limitations of traditional modeling approaches.

#### AdaBoost

AdaBoost builds a sequence of small decision trees, where each new tree focuses on the windows the earlier trees predicted worst. One model was trained for systolic and one for diastolic blood pressure.

- **Split:** the same record-level GroupShuffleSplit as the baseline (80% train, 20% test), with 20% of the training records held out again as a validation set. Checks confirmed no record appears in more than one set.
- **Tuning:** tree depth (3, 5), learning rate (0.05, 0.1, 0.5), and number of trees (50, 100, 200), scored on validation MAE. To keep the search fast, it used a random 25% of the training records.
- **Best settings:** depth 5, learning rate 0.05, 50 trees for both targets. Adding more trees made validation error worse, because AdaBoost kept focusing on windows with extreme blood pressure labels.
- **Final model:** retrained on all training records and scored once on the test set.

### Phase 2: Advanced Modeling

Our team explored additional modeling approaches, including:

- Light Gradient Boosting Machine (LightGBM)
- Temporal Convolutional Network (TCN)
- One-Dimensional Residual Neural Network (1D ResNet)

These experiments allowed us to investigate both feature-based prediction and direct waveform learning.

### PPG + ECG ResNet

An additional ResNet experiment was conducted to investigate whether incorporating ECG alongside PPG could improve blood pressure estimation.

This experiment used ten-second windows containing 1,250 samples per channel, resulting in 261,654 usable windows.

The model was evaluated using a check set containing 13,777 windows. Differences in architecture, preprocessing, and dataset splitting prevented a controlled comparison with the final PPG-only ResNet.

### Final Model: PPG-Only 1D ResNet

The final model selected by our team was an unweighted 1D ResNet that uses normalized PPG waveforms as its input.

The model uses convolutional layers and residual connections to learn waveform characteristics associated with systolic and diastolic blood pressure. Pooling layers summarize the learned features before the model produces two blood pressure estimates.

The final model configuration included:

| Configuration | Value |
|---|---|
| Architecture | 1D ResNet |
| Input Signal | PPG only |
| Window Length | 5 seconds |
| Input Samples | 625 |
| Output | Systolic and diastolic blood pressure |
| Training Epochs | 50 |
| Best Checkpoint | Epoch 44 |
| Model Selection Metric | Validation MAE |

A weighted loss approach was also investigated to address less common blood pressure ranges. However, the unweighted model achieved better combined validation MAE and was selected as the final solution.

### Evaluation Metrics

Model performance was evaluated using the following regression metrics:

- Mean Absolute Error (MAE): Measures the average absolute difference between predicted and reference blood pressure.
- Root Mean Squared Error (RMSE): Places greater emphasis on larger prediction errors.
- R² Score: Measures how much of the variation in the target values is explained by the model.

## 💻 Code Highlights

| Notebook/File | Description |
|---|---|
| `Main_Code.ipynb` | Final PPG-only ResNet, data preprocessing, recording-level splitting, XGBoost comparison, and model evaluation. |
| `Resnet_with_ECG.ipynb` | ResNet experiment incorporating both PPG and ECG signals, including preprocessing, training, and evaluation. |
| `requirements.txt` | Python dependencies required to run the project notebooks. |
| `README.md` | Project documentation, setup instructions, methodology, results, and limitations. |
| `Sept.ipynb` (`Anitra` branch) | Early data exploration: 5-second windows, SBP/DBP labels from ABP peaks, cleaning rules, and EDA plots. |
| `KNN_Final.ipynb` (`Anitra` branch) | KNN feature engineering and selection, k tuning, and final test results. |
| `TCN.ipynb` (`Anitra` branch) | TCN trained on raw PPG windows, six training runs, test results, and findings. |
| `moyin_models.ipynb` (`moyin` branch) | AdaBoost: record-level validation split, shared evaluation function, tuning, test results, comparison with the published UCI benchmark, and feature importance. |

---
Each team member's model notebooks live on their own branch, named after them, rather than on `main`. To find one, switch to that person's branch on this GitHub's repository. Notebooks in the table above that list a branch are on that branch.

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
- KNN with handcrafted PPG features performed about the same as the mean prediction baseline, suggesting the features carried little blood pressure information on their own.
- AdaBoost reached a systolic MAE of 16.70 mmHg and a diastolic MAE of 8.62 mmHg, about 6% and 3% better than the mean prediction baseline. This matches the AdaBoost result published for the UCI dataset (16.86 and 8.67 mmHg). The features AdaBoost relied on most were the PPG interquartile range and VPG kurtosis for systolic, and PPG skewness and VPG kurtosis for diastolic.
- The TCN, which learns directly from PPG waveforms, was about 7% more accurate than the mean prediction baseline but did not meet the AAMI error standard.

### Clinical Applicability

Although ResNet demonstrated promising results, the model did not meet the referenced AAMI blood pressure error benchmark.

Further improvements in prediction accuracy, patient-level validation, and clinical testing are necessary before this approach can be considered for clinical or commercial deployment.

**Disclaimer:** This project is intended for educational and research purposes and should not be used for medical diagnosis or treatment.



---

## 🚀 **Next Steps**

- Evaluate the model using datasets with reliable patient identifiers to verify patient-level separation.
- Improve prediction accuracy for unusually high and low blood pressure values.
- Explore additional datasets to evaluate model generalization.
- Conduct a controlled comparison of PPG-only and PPG + ECG models using consistent preprocessing and dataset splits.
- Further investigate feature engineering, model architectures, and hyperparameter optimization.
- Explore calibrated blood pressure estimation as a separate approach.

---

## 📝 **License**

This project's source code is licensed under the [MIT License](LICENSE).

The Cuff-Less Blood Pressure Estimation dataset is licensed separately under the [Creative Commons Attribution 4.0 International License](https://creativecommons.org/licenses/by/4.0/). Please refer to the original dataset source for its licensing and attribution requirements.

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
